#!/usr/bin/env python3
"""Emit SettingsTreeGenerated and SettingsAccessGenerated from settings-tree.json.

Gradle calls: python3 app/gen-settings-tree.py <tree.json> <ktOutDir>
"""
import copy
import hashlib
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


class SettingsTreeError(SystemExit):
    """A settings-tree failure. SystemExit so the Gradle task prints this text, not a traceback."""


class TreeNode(dict):
    def __init__(self, items=(), key_lines=None):
        super().__init__(items)
        self.key_lines = {} if key_lines is None else dict(key_lines)

    def __deepcopy__(self, memo):
        clone = TreeNode((), self.key_lines)
        memo[id(self)] = clone
        for key, value in self.items():
            clone[copy.deepcopy(key, memo)] = copy.deepcopy(value, memo)
        return clone


def loads_settings_tree(data):
    # A comma after the last value of a list or object is not part of the tree.
    if isinstance(data, (bytes, bytearray)):
        text = data.decode("utf-8")
    else:
        text = data
    stripped = _without_trailing_commas(text)
    value = json.loads(stripped)
    mirror = _LineScan(stripped).parse()
    return _attach_lines(value, mirror)


def parse_settings_text(text):
    try:
        return loads_settings_tree(text)
    except json.JSONDecodeError as exc:
        raise SettingsTreeError(
            "settings-tree.json:%d:%d: JSON syntax error: %s" % (exc.lineno, exc.colno, exc.msg)
        ) from None


def _origin_line(node):
    if not isinstance(node, TreeNode):
        return None
    lines = node.key_lines
    for key in ("setting", "group", "section", "editor"):
        if key in lines:
            return lines[key]
    if lines:
        return min(lines.values())
    return None


def _own_text(node):
    # The node's own group or setting, title, and type. Not children.
    if not isinstance(node, dict):
        return ""
    if "group" not in node and "setting" not in node:
        return ""
    lines = []
    for key in ("group", "setting", "title", "type"):
        if key not in node:
            continue
        value = node[key]
        if isinstance(value, (dict, list)):
            continue
        lines.append("%s %r" % (key, value))
    return "\n".join(lines)


def _tree_fail(node, rule, ident=None):
    if ident is None and isinstance(node, dict):
        ident = node.get("group") or node.get("setting") or node.get("section") or node.get("editor") or ""
    ident = ident or ""
    line = _origin_line(node) if isinstance(node, dict) else None
    if line:
        head = "settings-tree.json:%d: %s: %s" % (line, ident, rule)
    elif ident:
        head = "settings-tree.json: %s: %s" % (ident, rule)
    else:
        head = "settings-tree.json: %s" % rule
    own = _own_text(node) if isinstance(node, dict) else ""
    if own:
        head = head + "\n" + own
    raise SettingsTreeError(head)


class _LineScan:
    # Key lines for the comma-stripped text. Line numbers match the file: only commas are removed.

    def __init__(self, text):
        self.text = text
        self.n = len(text)
        self.i = 0
        self.line = 1

    def parse(self):
        self._skip()
        value = self._value()
        self._skip()
        if self.i != self.n:
            self._fail("Extra data")
        return value

    def _peek(self):
        if self.i >= self.n:
            return ""
        return self.text[self.i]

    def _bump(self):
        char = self.text[self.i]
        self.i += 1
        if char == "\n":
            self.line += 1
        return char

    def _skip(self):
        # An empty peek is a substring of every string, so test the index first.
        while self.i < self.n and self.text[self.i] in " \t\r\n":
            self._bump()

    def _fail(self, msg):
        raise json.JSONDecodeError(msg, self.text, self.i)

    def _value(self):
        self._skip()
        char = self._peek()
        if char == "{":
            return self._object()
        if char == "[":
            return self._array()
        if char == '"':
            self._string()
            return None
        if char in "-0123456789":
            self._number()
            return None
        if char == "t":
            self._literal("true")
            return None
        if char == "f":
            self._literal("false")
            return None
        if char == "n":
            self._literal("null")
            return None
        self._fail("Expecting value")

    def _object(self):
        self._bump()
        keys = {}
        vals = {}
        self._skip()
        if self._peek() == "}":
            self._bump()
            return {"keys": keys, "vals": vals}
        while True:
            self._skip()
            if self._peek() != '"':
                self._fail("Expecting property name")
            line = self.line
            key = self._string()
            keys[key] = line
            self._skip()
            if self._peek() != ":":
                self._fail("Expecting ':'")
            self._bump()
            vals[key] = self._value()
            self._skip()
            char = self._peek()
            if char == ",":
                self._bump()
                self._skip()
                if self._peek() == "}":
                    self._bump()
                    break
                continue
            if char == "}":
                self._bump()
                break
            self._fail("Expecting ',' delimiter")
        return {"keys": keys, "vals": vals}

    def _array(self):
        self._bump()
        items = []
        self._skip()
        if self._peek() == "]":
            self._bump()
            return {"items": items}
        while True:
            items.append(self._value())
            self._skip()
            char = self._peek()
            if char == ",":
                self._bump()
                self._skip()
                if self._peek() == "]":
                    self._bump()
                    break
                continue
            if char == "]":
                self._bump()
                break
            self._fail("Expecting ',' delimiter")
        return {"items": items}

    def _string(self):
        start = self.i
        if self._peek() != '"':
            self._fail("Expecting string")
        self._bump()
        while True:
            char = self._peek()
            if char == "":
                self._fail("Unterminated string")
            if char == "\\":
                self._bump()
                if self._peek() == "":
                    self._fail("Bad escape")
                self._bump()
                continue
            if char == '"':
                self._bump()
                break
            self._bump()
        return json.loads(self.text[start:self.i])

    def _number(self):
        while self.i < self.n and self.text[self.i] in "0123456789+-.eE":
            self._bump()

    def _literal(self, word):
        if not self.text.startswith(word, self.i):
            self._fail("Expecting value")
        for _ in word:
            self._bump()


def _attach_lines(value, mirror):
    if isinstance(value, dict):
        keys = mirror.get("keys", {}) if isinstance(mirror, dict) else {}
        vals = mirror.get("vals", {}) if isinstance(mirror, dict) else {}
        node = TreeNode((), keys)
        for key, item in value.items():
            node[key] = _attach_lines(item, vals.get(key))
        return node
    if isinstance(value, list):
        items = mirror.get("items", []) if isinstance(mirror, dict) else []
        return [
            _attach_lines(item, items[index] if index < len(items) else None)
            for index, item in enumerate(value)
        ]
    return value


def _without_trailing_commas(text):
    out = []
    i = 0
    n = len(text)
    in_str = False
    esc = False
    last = ""
    while i < n:
        c = text[i]
        if in_str:
            out.append(c)
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
                last = '"'
            i += 1
            continue
        if c == '"':
            in_str = True
            out.append(c)
            i += 1
            continue
        if c == ",":
            j = i + 1
            while j < n and text[j] in " \t\r\n":
                j += 1
            if j < n and text[j] in "]}" and last in '0123456789"el]}':
                i += 1
                continue
            out.append(c)
            last = ","
            i += 1
            continue
        out.append(c)
        if c not in " \t\r\n":
            last = c
        i += 1
    return "".join(out)


def walk_nodes(nodes, visit):
    for node in nodes:
        visit(node)
        for key in ("children", "settings"):
            if isinstance(node.get(key), list) and node[key] and isinstance(node[key][0], dict):
                walk_nodes(node[key], visit)


def all_leaves(doc):
    found = []
    def visit(node):
        if "setting" in node:
            found.append(node)
    for section in doc["sections"]:
        walk_nodes([section], visit)
    return found


def groups_of(doc):
    found = []
    def visit(node):
        if "group" in node:
            found.append(node)
    for section in doc["sections"]:
        walk_nodes([section], visit)
    return found


def kt_string(value):
    text = str(value).replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")
    return '"' + text + '"'


def _android_unescape(text):
    if text is None:
        return ""
    out = []
    i = 0
    simple = {"n": "\n", "t": "\t", "'": "'", '"': '"', "\\": "\\", "r": "\r"}
    while i < len(text):
        if text[i] == "\\" and i + 1 < len(text):
            nxt = text[i + 1]
            if nxt in simple:
                out.append(simple[nxt])
                i += 2
                continue
            if nxt == "u" and i + 5 < len(text):
                hexv = text[i + 2:i + 6]
                try:
                    out.append(chr(int(hexv, 16)))
                    i += 6
                    continue
                except ValueError:
                    pass
            out.append(nxt)
            i += 2
            continue
        out.append(text[i])
        i += 1
    return "".join(out)


class _Catalog:
    def __init__(self, strings, plurals):
        self.strings = strings
        self.plurals = plurals
        owners = {}
        for name, text in strings.items():
            owners.setdefault(text, []).append(name)
        self.owners = owners


def load_string_catalog(tree_path, strings_path=None):
    if strings_path is None:
        path = Path(tree_path).resolve().parents[1] / "res" / "values" / "strings.xml"
    else:
        path = Path(strings_path)
    root = ET.parse(path).getroot()
    strings = {}
    plurals = {}
    for el in root:
        name = el.attrib.get("name")
        if el.tag == "string":
            strings[name] = _android_unescape(el.text)
        elif el.tag == "plurals":
            plurals[name] = {
                item.attrib.get("quantity"): _android_unescape(item.text) for item in el
            }
    return _Catalog(strings, plurals)


# Same English, different resources. The name is the one this tree already uses.
_CHOICE_NAME = {
    ("tlsMode", "None"): "settings_tls_none",
    ("smtpTlsMode", "None"): "settings_tls_none",
    ("sieveTlsMode", "None"): "settings_tls_none",
    ("previewSize", "None"): "settings_preview_none",
    ("previewSize", "Large"): "settings_preview_large",
    ("density", "Large"): "label_large",
    ("threadIndexStyle", "Expanded"): "settings_thread_expanded",
    ("threadIndexStyle", "Collapsed"): "settings_thread_collapsed",
    ("readerDisplay", "Html"): "label_html",
    ("readerDisplay", "Flowed"): "settings_flowed_text",
    ("clientSortCollation", "plain"): "setting_clientSortCollation_plain",
    ("dsnMode", "Off"): "settings_dsn_off",
    ("compression", "Off"): "settings_compression_off",
    ("compression", "On"): "settings_compression_on",
}

_SUMMARY_NAME = {
    ("watched_folders", "None"): "settings_watched_none",
    ("folder_views", "%1$s, %2$s"): "settings_sort_line",
    ("folders", "%1$s, %2$s"): "settings_sort_line",
    ("display", "%1$s, %2$s"): "settings_display_line",
    ("slower", "On"): "settings_slower_on",
    ("slower", "Off"): "settings_slower_off",
    ("performance", "On"): "settings_slower_on",
    ("performance", "Off"): "settings_slower_off",
    ("custom_panel_layout", "Custom panel layout"): "layout_custom",
    ("forwarding", "Forward as attachment"): "settings_forward_attachment",
}

# Leaf titles whose English is also some other resource. The name is the one the leaf uses now.
_LEAF_TITLE = {
    "signature": "settings_signature",
    "quotePrefix": "pinerc_quote_prefix",
    "dsnMode": "settings_dsn",
    "forwardAsAttachment": "settings_forward_attachment",
    "readerDisplay": "setting_bodyView_title",
}


def _owners(catalog, sentence):
    return list(catalog.owners.get(sentence, []))


def _non_group(names):
    return [name for name in names if not name.startswith("settings_group_")]


def _one_name(sentence, names, where):
    # One resource with this sentence may be shared. More than one is not an error:
    # the slot keeps its own resource, or receives a new one. It does not pick among them.
    if len(names) == 1:
        return names[0]
    if not names:
        raise SettingsTreeError("settings-tree.json display %r at %s" % (sentence, where))
    return None


def _resource_name(catalog, value):
    return value in catalog.strings or value in catalog.plurals


def _string_name(catalog, sentence, prefer, where):
    if sentence in catalog.strings or sentence in catalog.plurals:
        return sentence
    names = _owners(catalog, sentence)
    if not names:
        raise SettingsTreeError("settings-tree.json display %r at %s" % (sentence, where))
    if prefer is not None and prefer in names:
        return prefer
    return _one_name(sentence, names, where)


def _leaf_title(catalog, setting, sentence):
    if _resource_name(catalog, sentence):
        return sentence
    fixed = _LEAF_TITLE.get(setting)
    if fixed is not None and catalog.strings.get(fixed) == sentence:
        return fixed
    names = _owners(catalog, sentence)
    prefer = "setting_%s_title" % setting
    if prefer in names:
        return prefer
    return _one_name(sentence, _non_group(names) or names, "leaf " + setting)


def _page_or_editor_title(catalog, sentence, where):
    if _resource_name(catalog, sentence):
        return sentence
    names = _owners(catalog, sentence)
    return _one_name(sentence, _non_group(names) or names, where)


def _group_title(catalog, group_id, sentence, slot=None):
    # Absent settings_group_<id>_title resolves to that name. align_display_english stores the JSON title.
    # An existing resource whose text differs still fails. Label and header are not required.
    if _resource_name(catalog, sentence):
        return sentence
    name = "settings_group_%s_title" % group_id
    if name not in catalog.strings:
        return name
    if catalog.strings.get(name) == sentence:
        return name
    rule = "resource %s is %r not %r" % (name, catalog.strings.get(name), sentence)
    line = slot.get("line") if isinstance(slot, dict) else None
    own = slot.get("own") if isinstance(slot, dict) else ""
    if line:
        head = "settings-tree.json:%d: %s: %s" % (line, group_id, rule)
    else:
        head = "settings-tree.json: %s: %s" % (group_id, rule)
    if own:
        head = head + "\n" + own
    raise SettingsTreeError(head)


def _choice_name(catalog, setting, choice, sentence):
    if _resource_name(catalog, sentence):
        return sentence
    fixed = _CHOICE_NAME.get((setting, choice))
    return _string_name(catalog, sentence, fixed, "choice %s %s" % (setting, choice))


def _summary_name(catalog, owner, sentence):
    if _resource_name(catalog, sentence):
        return sentence
    fixed = _SUMMARY_NAME.get((owner, sentence))
    return _string_name(catalog, sentence, fixed, "summary " + owner)


def _plural_name(catalog, sentence, count):
    if sentence in catalog.plurals or sentence in catalog.strings:
        return sentence
    names = [name for name, quant in catalog.plurals.items() if quant.get("other") == sentence]
    if count == "$accounts" and "settings_account_count" in names:
        return "settings_account_count"
    return _one_name(sentence, names, "plural")


def _titles_name(catalog, setting, key, sentence):
    if _resource_name(catalog, sentence):
        return sentence
    prefer = None
    if setting == "defaultView" and key == "true":
        prefer = "reader_newest"
    return _string_name(catalog, sentence, prefer, "titles %s %s" % (setting, key))


def _is_leaf(node):
    return isinstance(node, dict) and "type" in node and isinstance(node.get("setting"), str)


def _is_group(node):
    return isinstance(node, dict) and isinstance(node.get("group"), str) and "children" in node


def _is_page(node):
    return (
        isinstance(node, dict)
        and isinstance(node.get("section"), str)
        and "children" in node
        and "setting" not in node
    )


def _is_editor(node):
    return (
        isinstance(node, dict)
        and isinstance(node.get("editor"), str)
        and "type" not in node
        and "setting" not in node
    )


def _is_note(node):
    # A sentence or a line. Not a group, a setting, an editor, or a section.
    if not isinstance(node, dict):
        return False
    if any(key in node for key in ("group", "setting", "editor", "section", "type")):
        return False
    return "text" in node or "line" in node


def _note_name(catalog, sentence):
    if _resource_name(catalog, sentence):
        return sentence
    return _string_name(catalog, sentence, None, "note")


def _resolve_note(node, catalog, bound):
    # The slot id is the sentence, so moving the note keeps the resource name.
    text = node.get("text")
    if not isinstance(text, str) or text == "":
        return
    sentence = node.get("_note_sentence")
    if not isinstance(sentence, str) or sentence == "":
        sentence = text
        node["_note_sentence"] = sentence
    node["text"] = _use_name(bound, sentence, lambda: _note_name(catalog, sentence))


def _note_slot(node, owner, out):
    text = node.get("text")
    if not isinstance(text, str) or text == "":
        return
    slot_id = node.get("_note_sentence")
    if not isinstance(slot_id, str) or slot_id == "":
        slot_id = text
    for item in out:
        if item["id"] == slot_id:
            return
    _add_slot(out, slot_id, text, False, "note", {"owner": owner}, node)


def _use_name(bound, slot_id, lookup):
    if bound is not None:
        name = bound.get(slot_id)
        if isinstance(name, str) and name:
            return name
    found = lookup()
    if found:
        return found
    raise SettingsTreeError("settings-tree.json: %s: display name unresolved" % slot_id)


def _slot_fields(node):
    return {"line": _origin_line(node) or 0, "own": _own_text(node)}


def _resolve_node(node, owner, catalog, bound, scope, as_child=False):
    if isinstance(node, list):
        for index, item in enumerate(node):
            _resolve_node(item, owner, catalog, bound, "%s/%s" % (scope, index), as_child)
        return
    if not isinstance(node, dict):
        return
    if as_child and _is_note(node):
        _resolve_note(node, catalog, bound)
        return
    if _is_leaf(node):
        owner = node["setting"]
        scope = "leaf:" + owner
        if isinstance(node.get("title"), str):
            sentence = node["title"]
            node["title"] = _use_name(
                bound, scope + ":title", lambda: _leaf_title(catalog, owner, sentence)
            )
        choices = node.get("choiceTitles")
        if isinstance(choices, dict):
            for key, value in list(choices.items()):
                if isinstance(value, str):
                    choices[key] = _use_name(
                        bound,
                        scope + ":choice:" + str(key),
                        lambda value=value, key=key: _choice_name(catalog, owner, key, value),
                    )
    elif _is_group(node):
        owner = node["group"]
        scope = "group:" + owner
        if isinstance(node.get("title"), str):
            sentence = node["title"]
            place = _slot_fields(node)
            node["title"] = _use_name(
                bound,
                scope + ":title",
                lambda: _group_title(catalog, owner, sentence, place),
            )
    elif _is_page(node):
        owner = node["section"]
        scope = "section:" + owner
        if isinstance(node.get("title"), str):
            sentence = node["title"]
            node["title"] = _use_name(
                bound,
                scope + ":title",
                lambda: _page_or_editor_title(catalog, sentence, "section " + owner),
            )
    elif _is_editor(node):
        owner = node["editor"]
        scope = "editor:" + owner
        if isinstance(node.get("title"), str) and node["title"]:
            sentence = node["title"]
            node["title"] = _use_name(
                bound,
                scope + ":title",
                lambda: _page_or_editor_title(catalog, sentence, "editor " + owner),
            )
    else:
        if isinstance(node.get("title"), str):
            sentence = node["title"]
            node["title"] = _use_name(
                bound, scope + ":title", lambda: _string_name(catalog, sentence, None, "title")
            )
        if isinstance(node.get("text"), str):
            sentence = node["text"]
            node["text"] = _use_name(
                bound, scope + ":text", lambda: _summary_name(catalog, owner, sentence)
            )
        if isinstance(node.get("plural"), str):
            sentence = node["plural"]
            count = node.get("count") if isinstance(node.get("count"), str) else ""
            node["plural"] = _use_name(
                bound, scope + ":plural", lambda: _plural_name(catalog, sentence, count)
            )
        titles = node.get("titles")
        if isinstance(titles, dict):
            setting = node.get("setting") if isinstance(node.get("setting"), str) else owner
            for key, value in list(titles.items()):
                if isinstance(value, str):
                    titles[key] = _use_name(
                        bound,
                        scope + ":titles:" + str(key),
                        lambda value=value, key=key: _titles_name(catalog, setting, key, value),
                    )
    if isinstance(node.get("description"), str):
        sentence = node["description"]
        node["description"] = _use_name(
            bound, scope + ":description", lambda: _string_name(catalog, sentence, None, "description")
        )
    for key, value in node.items():
        if isinstance(value, (dict, list)):
            _resolve_node(
                value, owner, catalog, bound, scope + ":" + key, key in ("children", "settings")
            )


def resolve_display_names(doc, catalog, bound=None):
    # The file stores en-US sentences. Emitted Kotlin still uses the resource name.
    # bound is this slot's resource. A repeated sentence keeps that resource.
    copy_doc = copy.deepcopy(doc)
    _resolve_node(copy_doc, "", catalog, bound, "")
    return copy_doc


_BINDINGS_NAME = "settings-display-bindings.json"


def _android_escape(text):
    out = []
    for ch in text:
        if ch == "\\":
            out.append("\\\\")
        elif ch == "\n":
            out.append("\\n")
        elif ch == "\t":
            out.append("\\t")
        elif ch == "\r":
            out.append("\\r")
        elif ch == "'":
            out.append("\\'")
        elif ch == '"':
            out.append('\\"')
        elif ch == "&":
            out.append("&amp;")
        elif ch == "<":
            out.append("&lt;")
        else:
            out.append(ch)
    return "".join(out)


def _add_slot(out, slot_id, sentence, plural, role, meta, node=None):
    if not isinstance(sentence, str) or sentence == "":
        return
    item = {"id": slot_id, "sentence": sentence, "plural": plural, "role": role}
    item.update(meta)
    if node is not None:
        item["line"] = _origin_line(node) or 0
        item["own"] = _own_text(node)
    out.append(item)


def _display_slots(node, scope, owner, out, as_child=False):
    if isinstance(node, list):
        for index, item in enumerate(node):
            _display_slots(item, "%s/%s" % (scope, index), owner, out, as_child)
        return
    if not isinstance(node, dict):
        return
    if as_child and _is_note(node):
        # size, bold, font, and line are not sentences. The slot id is the sentence.
        _note_slot(node, owner, out)
        return
    if _is_leaf(node):
        scope = "leaf:" + node["setting"]
        owner = node["setting"]
        _add_slot(out, scope + ":title", node.get("title"), False, "leaf-title", {"setting": owner}, node)
        choices = node.get("choiceTitles")
        if isinstance(choices, dict):
            for key, value in choices.items():
                _add_slot(
                    out,
                    scope + ":choice:" + str(key),
                    value,
                    False,
                    "choice",
                    {"setting": owner, "choice": str(key)},
                    node,
                )
    elif _is_group(node):
        scope = "group:" + node["group"]
        owner = node["group"]
        _add_slot(out, scope + ":title", node.get("title"), False, "group-title", {"group": owner}, node)
    elif _is_page(node):
        scope = "section:" + node["section"]
        owner = node["section"]
        _add_slot(out, scope + ":title", node.get("title"), False, "section-title", {"section": owner}, node)
    elif _is_editor(node):
        scope = "editor:" + node["editor"]
        owner = node["editor"]
        if isinstance(node.get("title"), str) and node["title"]:
            _add_slot(out, scope + ":title", node["title"], False, "editor-title", {"editor": owner}, node)
    else:
        count = node.get("count") if isinstance(node.get("count"), str) else ""
        _add_slot(out, scope + ":title", node.get("title"), False, "summary-text", {"owner": owner}, node)
        _add_slot(out, scope + ":text", node.get("text"), False, "summary-text", {"owner": owner}, node)
        _add_slot(
            out,
            scope + ":plural",
            node.get("plural"),
            True,
            "summary-plural",
            {"owner": owner, "count": count},
            node,
        )
        titles = node.get("titles")
        if isinstance(titles, dict):
            setting = node.get("setting") if isinstance(node.get("setting"), str) else owner
            for key, value in titles.items():
                _add_slot(
                    out,
                    scope + ":titles:" + str(key),
                    value,
                    False,
                    "titles",
                    {"owner": owner, "setting": setting, "key": str(key)},
                    node,
                )
    if isinstance(node.get("description"), str):
        _add_slot(out, scope + ":description", node.get("description"), False, "description", {"owner": owner}, node)
    for key, value in node.items():
        if isinstance(value, (dict, list)):
            _display_slots(value, scope + ":" + key, owner, out, key in ("children", "settings"))


def _slot_list(doc):
    out = []
    _display_slots(doc, "", "", out)
    seen = set()
    for slot in out:
        if slot["id"] in seen:
            raise SystemExit("settings display slot repeated: " + slot["id"])
        seen.add(slot["id"])
    return out


def _lookup_slot(slot, catalog):
    role = slot["role"]
    sentence = slot["sentence"]
    try:
        if role == "leaf-title":
            return _leaf_title(catalog, slot["setting"], sentence)
        if role == "choice":
            return _choice_name(catalog, slot["setting"], slot["choice"], sentence)
        if role == "group-title":
            return _group_title(catalog, slot["group"], sentence, slot)
        if role == "section-title":
            return _page_or_editor_title(catalog, sentence, "section " + slot["section"])
        if role == "editor-title":
            return _page_or_editor_title(catalog, sentence, "editor " + slot["editor"])
        if role == "description":
            return _string_name(catalog, sentence, None, "description")
        if role == "summary-text":
            return _summary_name(catalog, slot.get("owner") or "", sentence)
        if role == "summary-plural":
            return _plural_name(catalog, sentence, slot.get("count") or "")
        if role == "titles":
            return _titles_name(catalog, slot.get("setting") or slot.get("owner") or "", slot.get("key") or "", sentence)
        if role == "note":
            return _note_name(catalog, sentence)
    except SystemExit:
        # A missing sentence is allocated, or the slot keeps its resource.
        # A repeated sentence is not an error and is not retargeted.
        # A group title whose stored text differs still fails. A missing one does not.
        if role == "group-title":
            raise
        return None
    return None


def _resolved_names(doc, catalog, bound=None):
    resolved = resolve_display_names(doc, catalog, bound)
    named = {}
    for slot in _slot_list(resolved):
        named[slot["id"]] = slot["sentence"]
    return named


def _resource_sentence(catalog, name):
    if name in catalog.plurals:
        return catalog.plurals[name].get("other")
    return catalog.strings.get(name)


def _set_owner(catalog, name, old, sentence):
    if old is not None:
        owners = catalog.owners.get(old, [])
        if name in owners:
            owners.remove(name)
        if not owners and old in catalog.owners:
            del catalog.owners[old]
    catalog.owners.setdefault(sentence, [])
    if name not in catalog.owners[sentence]:
        catalog.owners[sentence].append(name)


def _add_missing_string(catalog, edits, name, sentence):
    # The group name is chosen before the resource exists. Only align_display_english writes it.
    if not isinstance(name, str) or name in catalog.strings or name in catalog.plurals:
        return
    _set_string(catalog, name, sentence)
    edits.append(("new-string", name, sentence))


def _report_created(edits, report_new, write):
    if write or not report_new:
        return
    for edit in edits:
        if edit[0] in ("new-string", "new-plural"):
            print(edit[1])


def _set_string(catalog, name, sentence):
    old = catalog.strings.get(name)
    if old == sentence and name not in catalog.plurals:
        return False
    _set_owner(catalog, name, old, sentence)
    catalog.strings[name] = sentence
    return True


def _set_plural_other(catalog, name, sentence):
    # When one and other are the same sentence, both move. A distinct one stays.
    quant = catalog.plurals.get(name)
    if quant is None:
        catalog.plurals[name] = {"one": sentence, "other": sentence}
        return "both"
    old_other = quant.get("other")
    if old_other == sentence:
        return None
    same = quant.get("one") == old_other
    quant["other"] = sentence
    if same:
        quant["one"] = sentence
        return "both"
    return "other"


def _alloc_name(catalog, slot_id):
    raw = re.sub(r"[^A-Za-z0-9]+", "_", slot_id).strip("_").lower()
    if not raw or raw[0].isdigit():
        raw = "s_" + raw
    base = raw
    if len(base) > 70:
        digest = hashlib.sha1(slot_id.encode("utf-8")).hexdigest()[:8]
        base = base[:60].rstrip("_") + "_" + digest
    name = base
    number = 2
    while name in catalog.strings or name in catalog.plurals:
        name = "%s_%d" % (base, number)
        number += 1
    return name


def _write_if_changed(path, text):
    path = Path(path)
    if path.is_file() and path.read_text(encoding="utf-8") == text:
        return False
    path.write_text(text, encoding="utf-8")
    return True


def _apply_string_xml(strings_path, catalog, edits):
    if not edits:
        return False
    path = Path(strings_path)
    original = path.read_text(encoding="utf-8")
    text = original
    additions = []
    for edit in edits:
        kind, name, sentence = edit[0], edit[1], edit[2]
        escaped = _android_escape(sentence)
        if kind == "string":
            pattern = re.compile(
                r'(<string name="%s">)(.*?)(</string>)' % re.escape(name),
                re.DOTALL,
            )
            updated, count = pattern.subn(lambda match: match.group(1) + escaped + match.group(3), text, count=1)
            if count != 1:
                raise SystemExit("strings.xml missing string " + name)
            text = updated
        elif kind == "plural":
            pattern = re.compile(
                r'(<plurals name="%s">)(.*?)(</plurals>)' % re.escape(name),
                re.DOTALL,
            )
            match = pattern.search(text)
            if match is None:
                raise SystemExit("strings.xml missing plural " + name)
            block = match.group(2)

            def replace_quantity(body, quantity):
                item = re.compile(
                    r'(<item quantity="%s">)(.*?)(</item>)' % quantity,
                    re.DOTALL,
                )
                replaced, count = item.subn(lambda found: found.group(1) + escaped + found.group(3), body, count=1)
                if count != 1:
                    raise SystemExit("strings.xml missing plural %s %s" % (name, quantity))
                return replaced

            block = replace_quantity(block, "other")
            if len(edit) > 3 and edit[3] == "both":
                block = replace_quantity(block, "one")
            text = text[: match.start(2)] + block + text[match.end(2) :]
        elif kind == "new-string":
            additions.append('    <string name="%s">%s</string>' % (name, escaped))
        elif kind == "new-plural":
            additions.append(
                "    <plurals name=\"%s\">\n        <item quantity=\"one\">%s</item>\n        <item quantity=\"other\">%s</item>\n    </plurals>"
                % (name, escaped, escaped)
            )
        else:
            raise SystemExit("strings.xml edit " + kind)
    if additions:
        marker = "</resources>"
        at = text.rfind(marker)
        if at < 0:
            raise SystemExit("strings.xml missing resources")
        block = "\n".join(additions) + "\n"
        text = text[:at] + block + text[at:]
    if text == original:
        return False
    path.write_text(text, encoding="utf-8")
    return True


def align_display_english(
    tree_path, strings_path=None, binding_path=None, write=True, report_new=False, write_bindings=None
):
    # A settings-tree sentence keeps the Android resource name it already has.
    # A shared name stays on the uses whose English did not change.
    # write is false for --check: same failures, no strings.xml write.
    # write_bindings follows write unless set. Gradle and emit pass false: they do not write the repo file.
    if write_bindings is None:
        write_bindings = write
    tree_path = Path(tree_path)
    if strings_path is None:
        strings_path = tree_path.resolve().parents[1] / "res" / "values" / "strings.xml"
    strings_path = Path(strings_path)
    if binding_path is None:
        binding_path = Path(__file__).resolve().parent / _BINDINGS_NAME
    binding_path = Path(binding_path)
    doc = parse_settings_text(tree_path.read_bytes())
    validate_doc(doc)
    catalog = load_string_catalog(tree_path, strings_path)
    slots = _slot_list(doc)
    if not binding_path.is_file():
        named = _resolved_names(doc, catalog)
        if set(named) != set(slot["id"] for slot in slots):
            raise SettingsTreeError("settings display slots do not match resolved names")
        edits = []
        for slot in slots:
            if slot["role"] == "group-title":
                _add_missing_string(catalog, edits, named.get(slot["id"]), slot["sentence"])
        body = json.dumps(named, ensure_ascii=False, indent=2, sort_keys=True) + "\n"
        if write:
            _apply_string_xml(strings_path, catalog, edits)
        if write_bindings:
            _write_if_changed(binding_path, body)
        if not write:
            _report_created(edits, report_new, write)
        return set(named.values())

    saved = json.loads(binding_path.read_text(encoding="utf-8"))
    if not isinstance(saved, dict):
        raise SettingsTreeError("settings-tree.json: settings display bindings")
    assigned = {}
    for slot in slots:
        name = saved.get(slot["id"])
        if isinstance(name, str) and _resource_sentence(catalog, name) == slot["sentence"]:
            assigned[slot["id"]] = name
    edits = []
    for slot in slots:
        if slot["id"] in assigned:
            continue
        found = _lookup_slot(slot, catalog)
        if found:
            if slot["role"] == "group-title":
                _add_missing_string(catalog, edits, found, slot["sentence"])
            assigned[slot["id"]] = found
            continue
        previous = saved.get(slot["id"])
        keepers = [
            other
            for other in slots
            if other["id"] != slot["id"]
            and saved.get(other["id"]) == previous
            and other["id"] in assigned
        ]
        if isinstance(previous, str) and previous and not keepers and _resource_sentence(catalog, previous) is not None:
            sentence = slot["sentence"]
            if slot["plural"] or previous in catalog.plurals:
                plural_edit = _set_plural_other(catalog, previous, sentence)
                if plural_edit:
                    edits.append(("plural", previous, sentence, plural_edit))
            else:
                if _set_string(catalog, previous, sentence):
                    edits.append(("string", previous, sentence))
            assigned[slot["id"]] = previous
            saved[slot["id"]] = previous
            continue
        name = _alloc_name(catalog, slot["id"])
        if slot["plural"]:
            _set_plural_other(catalog, name, slot["sentence"])
            edits.append(("new-plural", name, slot["sentence"]))
        else:
            _set_string(catalog, name, slot["sentence"])
            edits.append(("new-string", name, slot["sentence"]))
        assigned[slot["id"]] = name
        saved[slot["id"]] = name
    if set(assigned) != set(slot["id"] for slot in slots):
        raise SettingsTreeError("settings-tree.json: display slot was not named")
    named = _resolved_names(doc, catalog, assigned)
    for slot_id, name in assigned.items():
        if named.get(slot_id) != name:
            raise SettingsTreeError(
                "settings-tree.json: display name drifted: %s -> %s, resolved %s"
                % (slot_id, name, named.get(slot_id))
            )
    if write:
        _apply_string_xml(strings_path, catalog, edits)
    if write_bindings:
        body = json.dumps(assigned, ensure_ascii=False, indent=2, sort_keys=True) + "\n"
        _write_if_changed(binding_path, body)
    if not write:
        _report_created(edits, report_new, write)
    return set(assigned.values())


def refresh_display_translations(machines, items, display_names, keywords, locale_tags):
    # The build packages the committed catalog. It does not write locale files or call a translator.
    return ""


def _remember_sentence(found, catalog, value):
    if not isinstance(value, str) or not value:
        return
    if value in catalog.strings:
        found.add(catalog.strings[value])
    elif value in catalog.plurals:
        other = catalog.plurals[value].get("other")
        if other:
            found.add(other)
    else:
        found.add(value)


def display_sentences(doc, catalog):
    found = set()

    def walk(node):
        if isinstance(node, list):
            for item in node:
                walk(item)
            return
        if not isinstance(node, dict):
            return
        _remember_sentence(found, catalog, node.get("title"))
        _remember_sentence(found, catalog, node.get("description"))
        _remember_sentence(found, catalog, node.get("text"))
        _remember_sentence(found, catalog, node.get("plural"))
        for key in ("choiceTitles", "titles"):
            mapped = node.get(key)
            if isinstance(mapped, dict):
                for value in mapped.values():
                    _remember_sentence(found, catalog, value)
        for value in node.values():
            if isinstance(value, (dict, list)):
                walk(value)

    walk(doc)
    return sorted(found)


# Names emit always adds, even when no binding slot owns them.
# titleOf("server") is settings_group_server_title. The tree has no server group.
_ALWAYS_RESOURCE_NAMES = (
    "settings_all_accounts_summary",
    "settings_logging_line",
    "settings_account_count",
    "sending_rule_numbered",
    "address_book_row",
    "label_arrival",
    "label_date",
    "label_from",
    "compose_subject",
    "compose_to",
    "compose_cc",
    "label_size",
    "label_thread",
    "label_ordered_subject",
    "drawer_delete",
    "label_move",
    "compose_reply",
    "compose_reply_all",
    "label_set_flag",
    "label_clear_flag",
    "label_flag_screen",
    "reader_next",
    "reader_previous",
    "no_action",
    "settings_group_server_title",
)

_RESOURCE_LITERAL = re.compile(r'SettingsTreeGenerated\.resource\(\s*"([^"]*)"\s*\)')


def emit(doc, kt_root, tree_bytes, tree_path):
    # English is build output. When the hand-written file is gone, use the same file the build writes.
    strings_path = _default_strings_path(tree_path)
    holder = None
    try:
        if not Path(strings_path).is_file():
            import tempfile
            holder = tempfile.TemporaryDirectory()
            strings_path = _synthesized_english(holder.name)
            align_display_english(tree_path, strings_path, write=False)
        else:
            align_display_english(tree_path, write_bindings=False)
        catalog = load_string_catalog(tree_path, strings_path)
    finally:
        if holder is not None:
            holder.cleanup()
    sentences = display_sentences(doc, catalog)
    binding_path = Path(__file__).resolve().parent / _BINDINGS_NAME
    bound = json.loads(binding_path.read_text(encoding="utf-8"))
    doc = resolve_display_names(doc, catalog, bound)
    leaves = all_leaves(doc)
    groups = groups_of(doc)
    by_key = {}
    for leaf in leaves:
        if leaf["setting"] in by_key:
            raise SystemExit("duplicate " + leaf["setting"])
        by_key[leaf["setting"]] = leaf
    fingerprint = hashlib.sha256(tree_bytes).hexdigest()
    kt_dir = Path(kt_root) / "org" / "dlang" / "liveimap" / "settings"
    kt_dir.mkdir(parents=True, exist_ok=True)
    resource_names = []
    plural_names = set()
    def add_res(name):
        if isinstance(name, str) and name and name not in resource_names:
            resource_names.append(name)
    def collect_strings(value):
        if isinstance(value, dict):
            if isinstance(value.get("text"), str):
                add_res(value["text"])
            if isinstance(value.get("plural"), str):
                plural_names.add(value["plural"])
                add_res(value["plural"])
            if isinstance(value.get("note"), str):
                add_res(value["note"])
            if isinstance(value.get("title"), str):
                add_res(value["title"])
            titles = value.get("titles")
            if isinstance(titles, dict):
                for item in titles.values():
                    add_res(item)
            choices = value.get("choiceTitles")
            if isinstance(choices, dict):
                for item in choices.values():
                    add_res(item)
            for child in value.values():
                collect_strings(child)
        elif isinstance(value, list):
            for item in value:
                collect_strings(item)
    collect_strings(doc)
    for name in _ALWAYS_RESOURCE_NAMES:
        add_res(name)
    plural_names.add("settings_account_count")
    resource_names = sorted(set(resource_names))
    def res_expr(name):
        kind = "plurals" if name in plural_names else "string"
        return "R.%s.%s" % (kind, name)
    group_ids = [group["group"] for group in groups]
    lines = [
        "package org.dlang.liveimap.settings",
        "",
        "import com.davidlang.liveimap.R",
        "",
        "object SettingsTreeGenerated {",
        "    const val fingerprint: String = %s" % kt_string(fingerprint),
        "    val groupIds: List<String> = listOf(%s)" % ", ".join(kt_string(i) for i in group_ids),
        "    val resourceNames: List<String> = listOf(%s)" % ", ".join(kt_string(n) for n in resource_names),
        "    private val resourceKeys: Array<String> = arrayOf(%s)" % ", ".join(kt_string(n) for n in resource_names),
        "    private val resourceIds: IntArray = intArrayOf(%s)" % ", ".join(res_expr(n) for n in resource_names),
        "    val pluralNames: List<String> = listOf(%s)" % ", ".join(kt_string(n) for n in sorted(plural_names)),
        "    private val sentenceKeys: Array<String> = arrayOf(%s)" % ", ".join(kt_string(n) for n in sentences),
        "",
        "    fun sentence(name: String): Boolean = sentenceKeys.binarySearch(name) >= 0",
        "",
        "    fun resource(name: String): Int {",
        "        val index = resourceKeys.binarySearch(name)",
        "        return if (index >= 0) resourceIds[index] else 0",
        "    }",
        "",
        "    fun titleOf(id: String): Int = resource(\"settings_group_${id}_title\")",
        "",
        "    private val titleKeys: Array<String> = arrayOf(%s)" % ", ".join(kt_string(leaf["setting"]) for leaf in sorted(leaves, key=lambda item: item["setting"])),
        "    private val titleIds: IntArray = intArrayOf(%s)" % ", ".join("R.string.%s" % leaf.get("title", "drawer_settings") for leaf in sorted(leaves, key=lambda item: item["setting"])),
        "",
        "    fun regTitle(key: String): Int {",
        "        val index = titleKeys.binarySearch(key)",
        "        return if (index >= 0) titleIds[index] else 0",
        "    }",
        "",
        "    fun warm(): Int {",
        "        var n = 0",
    ]
    for name in resource_names:
        lines.append("        n += resource(%s)" % kt_string(name))
    lines += [
        "        return n",
        "    }",
        "}",
        "",
        "object SettingsDefaults {",
    ]
    for leaf in leaves:
        if leaf.get("type") in UNSTORED_TYPES or "default" not in leaf:
            continue
        key = leaf["setting"]
        default = leaf["default"]
        try:
            stored = kt_type(leaf)
        except SystemExit:
            continue
        if stored == "Int" and isinstance(default, int) and not isinstance(default, bool):
            lines.append("    const val %s: Int = %s" % (key, int(default)))
        elif stored == "Long" and isinstance(default, int) and not isinstance(default, bool):
            lines.append("    const val %s: Long = %sL" % (key, int(default)))
        elif stored == "Boolean" and isinstance(default, bool):
            lines.append("    const val %s: Boolean = %s" % (key, "true" if default else "false"))
        elif key in ("tlsMode", "previewSize"):
            lines.append("    const val %s: String = %s" % (key, kt_string(default)))
    extra_max = by_key["extraIdleBudget"].get("max", 8)
    lines.append("    const val extraIdleBudgetMax: Int = %s" % int(extra_max))
    lines.append("}")
    lines.append("")
    lines.append(install_kotlin(doc))
    (kt_dir / "SettingsTreeGenerated.kt").write_text("\n".join(lines) + "\n")
    emit_access(doc, leaves, groups, kt_dir)
    print("groups", len(groups), "leaves", len(leaves), "fingerprint", fingerprint)


ENUM_CLASS = {
    "tlsMode": "TlsMode",
    "smtpTlsMode": "TlsMode",
    "smtpNoAuth": "SmtpNoAuth",
    "sieveTlsMode": "TlsMode",
    "passwordStorage": "PasswordStorageChoice",
    "threadIndexStyle": "ThreadIndexStyle",
    "inboxStart": "StartRule",
    "folderStart": "StartRule",
    "startAfterChange": "StartAfterChange",
    "pinercStartDefault": "PinercStartDefault",
    "readerDisplay": "org.dlang.liveimap.ui.reader.ReaderDisplay",
    "nonAsciiDisplay": "NonAsciiDisplay",
    "deletePolicy": "DeletePolicy",
    "saveNameRule": "SaveNameRule",
    "dsnMode": "org.dlang.liveimap.ui.compose.DsnMode",
    "theme": "ThemeMode",
    "density": "Density",
    "dateFormat": "DateFormat",
    "previewSize": "PreviewChoice",
    "clientSortCollation": "ClientSortCollation",
}

SET_FIELDS = set()

TYPE_OVERRIDE = {
    "defaultView": "FolderView",
    "folderViews": "Map<String, FolderView>",
    "folderStarts": "Map<String, StartRule>",
    "favorites": "List<FolderFavorite>",
    "addressBooks": "List<AddressBookEntry>",
    "inboundRules": "List<InboundRule>",
    "savedSearches": "List<SavedSearch>",
    "savedAdvanced": "List<SavedAdvanced>",
    "swipeTrailing": "SwipeBinding",
    "swipeLeading": "SwipeBinding",
    "readerSwipeTrailing": "SwipeBinding",
    "readerSwipeLeading": "SwipeBinding",
    "altAddresses": "List<String>",
    "watchedFolders": "List<String>",
    "sendingRules": "String",
    "indexBar": "IndexBarLayout",
    "selectionBar": "SelectionBarLayout",
    "folderBar": "FolderBarLayout",
    "readerToolbar": "ReaderToolbarLayout",
    "composeBar": "ComposeBarLayout",
}

# Readers that are not the type's ordinary decode. The id still comes from the JSON leaf.
DECODE_READER = {
    "authMechanism": "jsonString(it).trim().uppercase()",
    "sievePort": "parseSievePort(jsonLong(it).toString())",
}

SETTINGS_DEFAULT_ENUM = {
    "tlsMode",
    "previewSize",
}


def account_leaves(leaves):
    found = [leaf for leaf in leaves if leaf.get("scope") == "account"]
    for leaf in found:
        if leaf.get("derived"):
            raise SystemExit("derived account leaf " + leaf["setting"])
    return found


UNSTORED_TYPES = {"password", "checkServer", "pinerc", "settingsFile"}

INT_MAX = 2147483647
INT_MIN = -2147483648


def number_is_long(leaf):
    if leaf.get("many"):
        return False
    if "max" not in leaf or leaf.get("max") is None:
        return True
    limit = int(leaf["max"])
    return limit > INT_MAX or limit < INT_MIN


def kt_type(leaf):
    key = leaf["setting"]
    if key in ENUM_CLASS:
        return ENUM_CLASS[key]
    if key in TYPE_OVERRIDE:
        return TYPE_OVERRIDE[key]
    if key in SET_FIELDS:
        return "Set<String>"
    kind = leaf["type"]
    many = bool(leaf.get("many"))
    if kind in ("bool", "either", "Bool"):
        return "Boolean"
    if kind in ("number", "Int", "Long"):
        if many or kind == "IntList":
            return "List<Int>"
        if kind == "Long" or number_is_long(leaf):
            return "Long"
        return "Int"
    if kind in ("text", "String", "Encoded", "mailbox", "clientCert", "paneLayout", "rules"):
        return "List<String>" if many else "String"
    if kind == "StringList":
        return "List<String>"
    if kind == "IntList":
        return "List<Int>"
    if kind in ("choice", "Enum"):
        return "String"
    if kind == "folder":
        return "List<FolderFavorite>" if many else "String"
    if kind == "swipe":
        return "SwipeBinding"
    if kind == "toolbar":
        return TYPE_OVERRIDE[key]
    raise SystemExit("no Kotlin type for " + key)


def kt_default(leaf):
    key = leaf["setting"]
    typ = kt_type(leaf)
    default = leaf.get("default")
    if key == "smtpTlsMode":
        return "enumValueOf(SettingsDefaults.tlsMode)"
    if key in SETTINGS_DEFAULT_ENUM:
        return "enumValueOf(SettingsDefaults.%s)" % key
    if key == "clientSortCollation":
        if default == "locale":
            return "ClientSortCollation.Locale"
        if default == "plain":
            return "ClientSortCollation.Plain"
        raise SystemExit("clientSortCollation default")
    if key in ENUM_CLASS:
        return "%s.%s" % (ENUM_CLASS[key], default)
    if typ == "Int":
        return "SettingsDefaults.%s" % key
    if typ == "Long":
        return "SettingsDefaults.%s" % key
    if typ == "Boolean":
        return "true" if default else "false"
    if typ == "String":
        return kt_string("" if default is None else default)
    if typ == "List<Int>":
        if not default:
            return "emptyList()"
        return "listOf(%s)" % ", ".join(str(int(item)) for item in default)
    if typ == "FolderView":
        return "FolderView(SortKey.Arrival, true)"
    if typ == "SwipeBinding":
        action = "Delete"
        if isinstance(default, dict) and isinstance(default.get("action"), str):
            action = default["action"]
        return "SwipeBinding(SwipeAction.%s)" % action
    if typ == "IndexBarLayout":
        return "defaultIndexBar()"
    if typ == "SelectionBarLayout":
        return "defaultSelectionBar()"
    if typ == "FolderBarLayout":
        return "defaultFolderBar()"
    if typ == "ReaderToolbarLayout":
        return "defaultReaderToolbar()"
    if typ == "ComposeBarLayout":
        return "defaultComposeBar()"
    if typ == "List<AddressBookEntry>":
        return "emptyList()"
    if typ.startswith("Map"):
        if default not in (None, ""):
            raise SystemExit("map default " + key)
        return "emptyMap()"
    if typ.startswith("Set"):
        if default not in (None, "", []):
            raise SystemExit("set default " + key)
        return "emptySet()"
    if typ.startswith("List"):
        if default not in (None, "", []):
            raise SystemExit("list default " + key)
        return "emptyList()"
    raise SystemExit("default " + key)


JSON_EXPR = {
    "defaultView": "viewJson(defaultView)",
    "folderViews": "folderViewsJson(folderViews)",
    "folderStarts": "folderStartsJson(folderStarts)",
    "favorites": "favoritesJson(favorites)",
    "addressBooks": "addressBooksJson(addressBooks)",
    "inboundRules": "inboundRulesJson(inboundRules)",
    "savedSearches": "savedSearchesJson(savedSearches)",
    "savedAdvanced": "savedAdvancedJson(savedAdvanced)",
    "swipeTrailing": "swipeJson(swipeTrailing)",
    "swipeLeading": "swipeJson(swipeLeading)",
    "readerSwipeTrailing": "swipeJson(readerSwipeTrailing)",
    "readerSwipeLeading": "swipeJson(readerSwipeLeading)",
    "indexBar": "indexBarJson(indexBar)",
    "selectionBar": "selectionBarJson(selectionBar)",
    "folderBar": "folderBarJson(folderBar)",
    "readerToolbar": "readerToolbarJson(readerToolbar)",
    "composeBar": "composeBarJson(composeBar)",
}

JSON_READ = {
    "defaultView": "readView(it)",
    "folderViews": "readFolderViews(it)",
    "folderStarts": "readFolderStarts(it)",
    "favorites": "readFavorites(it)",
    "addressBooks": "readAddressBooks(it)",
    "inboundRules": "readInboundRules(it)",
    "savedSearches": "readSavedSearches(it)",
    "savedAdvanced": "readSavedAdvanced(it)",
    "swipeTrailing": "readSwipe(it)",
    "swipeLeading": "readSwipe(it)",
    "readerSwipeTrailing": "readSwipe(it)",
    "readerSwipeLeading": "readSwipe(it)",
    "indexBar": "readIndexBar(it)",
    "selectionBar": "readSelectionBar(it)",
    "folderBar": "readFolderBar(it)",
    "readerToolbar": "readReaderToolbar(it)",
    "composeBar": "readComposeBar(it)",
}


def json_expr(leaf):
    key = leaf["setting"]
    if key in JSON_EXPR:
        return JSON_EXPR[key]
    if key == "clientSortCollation":
        # The tree's choice words ("locale", "plain"), which the reader accepts; not the enum name.
        return "JsonValue.Str(clientSortCollationWord(clientSortCollation))"
    typ = kt_type(leaf)
    if typ == "Boolean":
        return "JsonValue.Bool(%s)" % key
    if typ == "Int":
        return "JsonValue.Num(%s.toLong())" % key
    if typ == "Long":
        return "JsonValue.Num(%s)" % key
    if typ == "String":
        return "JsonValue.Str(%s)" % key
    if typ == "List<Int>":
        return "intListJson(%s)" % key
    if typ == "List<String>":
        return "stringListJson(%s)" % key
    if key in ENUM_CLASS:
        return "JsonValue.Str(%s.name)" % key
    raise SystemExit("json " + key + " " + typ)


def encode_put(leaf):
    key = leaf["setting"]
    return 'put("%s", %s)' % (key, json_expr(leaf))


def decode_reader(leaf):
    key = leaf["setting"]
    if key in DECODE_READER:
        return DECODE_READER[key]
    if key in JSON_READ:
        return JSON_READ[key]
    typ = kt_type(leaf)
    if typ == "String":
        return "jsonString(it)"
    if typ == "Boolean":
        return "jsonBool(it)"
    if typ == "Int":
        return "jsonInt(it)"
    if typ == "Long":
        return "jsonLong(it)"
    if typ == "List<Int>":
        return "readIntList(it)"
    if typ == "List<String>":
        return "readStringList(it)"
    if key in ENUM_CLASS:
        return "enumValueOf<%s>(jsonString(it))" % ENUM_CLASS[key]
    raise SystemExit("decode " + key)


def special_decode(key):
    if key == "clientSortCollation":
        return "\n".join([
            'clientSortCollation = field("clientSortCollation", d.clientSortCollation) {',
            "    // Builds before the word fix wrote the enum name (Locale, Plain); read those as the word.",
            "    val word = jsonString(it).lowercase()",
            '    if (word != "locale" && word != "plain") throw IllegalArgumentException("clientSortCollation")',
            "    clientSortCollationOf(word)",
            "},",
        ])
    return None


def decode_line(leaf):
    key = leaf["setting"]
    special = special_decode(key)
    if special is not None:
        return special
    return '%s = field("%s", d.%s) { %s },' % (key, key, key, decode_reader(leaf))


def indent_block(text, spaces):
    pad = " " * spaces
    return "\n".join(pad + line if line else line for line in text.split("\n"))


def generated_account_record(leaves):
    fields = []
    names = []
    puts = []
    ui_puts = []
    ui_copy = []
    decoded = []
    for leaf in leaves:
        if leaf.get("type") in UNSTORED_TYPES:
            continue
        names.append('    "%s",' % leaf["setting"])
        if leaf.get("scope") == "ui":
            ui_puts.append("    " + encode_put(leaf))
            if not leaf.get("derived"):
                ui_copy.append("    %s = ui.%s," % (leaf["setting"], leaf["setting"]))
        else:
            puts.append("    " + encode_put(leaf))
        if leaf.get("derived"):
            continue
        fields.append("    val %s: %s = %s," % (leaf["setting"], kt_type(leaf), kt_default(leaf)))
        decoded.append(indent_block(decode_line(leaf), 8))
    return {
        "gen-fields": "\n".join(fields),
        "gen-names": "\n".join(names),
        "gen-encode": "\n".join(puts),
        "gen-ui-encode": "\n".join(ui_puts),
        "gen-ui-copy": "\n".join(ui_copy),
        "gen-decode": "\n".join(decoded),
    }


def emit_access(doc, leaves, groups, kt_dir):
    # Constructor fields, fieldNames, encode() lines and the decode table come from the JSON ids.
    template_path = Path(__file__).with_name("gen-account-template.kt")
    if not template_path.is_file():
        (kt_dir / "SettingsAccessGenerated.kt").write_text(access_stub())
        return
    body = template_path.read_text()
    for marker, text in generated_account_record(leaves).items():
        token = "/* @%s */" % marker
        if token not in body:
            raise SystemExit("missing " + token)
        body = body.replace(token, text, 1)
    global _FIELD_TYPES
    _FIELD_TYPES = {}
    for leaf in leaves:
        if not leaf.get("derived") and leaf.get("type") not in UNSTORED_TYPES:
            _FIELD_TYPES[leaf["setting"]] = kt_type(leaf)
    group_of = {}
    def visit(node, group):
        if "group" in node:
            group = node["group"]
        if "setting" in node and not node.get("derived") and node.get("type") not in UNSTORED_TYPES:
            group_of[node["setting"]] = group or node.get("scope") or "account"
        for key in ("children", "settings"):
            kids = node.get(key)
            if isinstance(kids, list):
                for child in kids:
                    if isinstance(child, dict):
                        visit(child, group)
    for section in doc["sections"]:
        visit(section, None)
    buckets = {}
    for key, group in group_of.items():
        buckets.setdefault(group, []).append(key)
    imports = account_imports()
    extra_imports = [
        "import org.dlang.liveimap.ui.toolbar.defaultReaderToolbar",
    ]
    have = set(imports.splitlines())
    missing_imports = [line for line in extra_imports if line not in have]
    if missing_imports:
        imports = imports + "\n" + "\n".join(missing_imports)
    parts = [
        "@file:JvmName(\"SettingsAccessGeneratedKt\")",
        "package org.dlang.liveimap.settings",
        "",
        "import android.content.Context",
        imports,
        "",
        body.rstrip(),
        "",
        generated_with(buckets),
        "",
        generated_ui(leaves),
        "",
    ]
    (kt_dir / "SettingsAccessGenerated.kt").write_text("\n".join(parts) + "\n")


def access_stub():
    return "\n".join([
        "@file:JvmName(\"SettingsAccessGeneratedKt\")",
        "package org.dlang.liveimap.settings",
        "",
        "// Template missing: app/gen-account-template.kt",
        "",
    ])


def generated_with(buckets):
    pairs = []
    for group, keys in buckets.items():
        for key in keys:
            pairs.append((key, group))
    pairs.sort()
    lines = [
        "class SettingValue(val text: String)",
        "",
        "private val accountKeys: Array<String> = arrayOf(%s)" % ", ".join(json.dumps(key) for key, _group in pairs),
        "private val accountGroups: Array<String> = arrayOf(%s)" % ", ".join(json.dumps(group) for _key, group in pairs),
        "",
        "fun Settings.withSetting(key: String, value: SettingValue): Settings {",
        "    val index = accountKeys.binarySearch(key)",
        "    if (index < 0) return this",
        "    return when (accountGroups[index]) {",
    ]
    for group in buckets:
        lines.append('        "%s" -> with_%s(key, value)' % (group, group))
    lines += [
        "        else -> this",
        "    }",
        "}",
        "",
        "fun Settings.getSetting(key: String): String {",
        "    val index = accountKeys.binarySearch(key)",
        "    if (index < 0) return \"\"",
        "    return when (accountGroups[index]) {",
    ]
    for group in buckets:
        lines.append('        "%s" -> get_%s(key)' % (group, group))
    lines += [
        '        else -> ""',
        "    }",
        "}",
        "",
    ]
    for group, keys in buckets.items():
        lines.append("fun Settings.with_%s(key: String, value: SettingValue): Settings = when (key) {" % group)
        for key in keys:
            lines.append('    "%s" -> %s' % (key, with_expr(key)))
        lines += ["    else -> this", "}", ""]
        lines.append("fun Settings.get_%s(key: String): String = when (key) {" % group)
        for key in keys:
            lines.append('    "%s" -> %s' % (key, get_expr(key)))
        lines += ['    else -> ""', "}", ""]
    lines += [
        "fun Settings.changedKeysAgainst(other: Settings): Set<String> {",
        "    val out = HashSet<String>()",
        "    for (key in accountKeys) {",
        "        if (getSetting(key) != other.getSetting(key)) out.add(key)",
        "    }",
        "    return out",
        "}",
        "",
    ]
    return "\n".join(lines)


COMPLEX = {
    "defaultView": ("encodeView(defaultView)", "parseView(value.text)"),
    "folderViews": ("encodeFolderViews(folderViews)", "parseFolderViews(value.text)"),
    "expandedFolders": (
        'expandedFolders.joinToString(";") { percentEncode(it) }',
        "parseExpanded(value.text)",
    ),
    "swipeTrailing": ("encodeSwipe(swipeTrailing)", "parseSwipe(value.text)"),
    "swipeLeading": ("encodeSwipe(swipeLeading)", "parseSwipe(value.text)"),
    "readerSwipeTrailing": ("encodeSwipe(readerSwipeTrailing)", "parseSwipe(value.text)"),
    "readerSwipeLeading": ("encodeSwipe(readerSwipeLeading)", "parseSwipe(value.text)"),
    "favorites": ("encodeFavorites(favorites)", "parseFavorites(value.text)"),
    "folderStarts": ("encodeFolderStarts(folderStarts)", "parseFolderStarts(value.text)"),
    "altAddresses": ("encodeAltAddresses(altAddresses)", "decodeAltAddresses(value.text)"),
    "completionSources": ("encodeCompletionSources(completionSources)", "decodeCompletionSources(value.text)"),
    "extraAddressBooks": ("encodeCompletionSources(extraAddressBooks)", "decodeCompletionSources(value.text)"),
    "globalAddressBooks": ("encodeCompletionSources(globalAddressBooks)", "decodeCompletionSources(value.text)"),
    "clientSortCollation": ("clientSortCollationWord(clientSortCollation)", "clientSortCollationOf(value.text)"),
    "hiddenCapabilities": ("encodeHiddenCapabilities(hiddenCapabilities)", "decodeHiddenCapabilities(value.text)"),
    "inboundRules": ("encodeInboundRules(inboundRules)", "decodeInboundRules(value.text)"),
    "watchedFolders": ("encodeWatchedFolders(watchedFolders)", "decodeWatchedFolders(value.text)"),
    "savedSearches": ("encodeSavedSearches(savedSearches)", "decodeSavedSearches(value.text)"),
    "savedAdvanced": ("encodeSavedAdvanced(savedAdvanced)", "decodeSavedAdvanced(value.text)"),
    "sortAskSkip": ("encodeWatchedFolders(sortAskSkip.sorted())", "decodeWatchedFolders(value.text).toSet()"),
    "threadAskSkip": ("encodeWatchedFolders(threadAskSkip.sorted())", "decodeWatchedFolders(value.text).toSet()"),
    "searchAskSkip": ("encodeWatchedFolders(searchAskSkip.sorted())", "decodeWatchedFolders(value.text).toSet()"),
    "fallbackAskSkip": ("encodeWatchedFolders(fallbackAskSkip.sorted())", "decodeWatchedFolders(value.text).toSet()"),
}


_FIELD_TYPES = {}


def field_types():
    if not _FIELD_TYPES:
        raise SystemExit("account field types are not loaded")
    return _FIELD_TYPES


def with_expr(key):
    special = {
        "jmapFolders": 'withMailAccess(this, value.text == "true")',
        "username": "copy(username = value.text, email = emailDefaultedFromUsername(value.text, email))",
        "tlsMode": 'withTlsMode(TlsMode.valueOf(value.text)).withoutPreserved("tlsMode")',
        "sieveTlsMode": 'copy(sieveTlsMode = TlsMode.valueOf(value.text)).withoutPreserved("sieveTlsMode")',
    }
    if key in special:
        return special[key]
    if key in JSON_READ:
        return "copy(%s = %s)" % (key, JSON_READ[key].replace("(it)", "(parseJson(value.text))"))
    typ = field_types().get(key, "String")
    if typ == "String":
        return "copy(%s = value.text)" % key
    if typ == "Int":
        return "copy(%s = value.text.toInt())" % key
    if typ == "Long":
        return "copy(%s = value.text.toLong())" % key
    if typ == "List<Int>":
        return "copy(%s = readIntList(parseJson(value.text)))" % key
    if typ == "List<String>":
        return "copy(%s = readStringList(parseJson(value.text)))" % key
    if typ == "Boolean":
        return "copy(%s = value.text == \"true\")" % key
    return "copy(%s = %s.valueOf(value.text))" % (key, typ)


def account_imports():
    source = Path(__file__).resolve().parent / "src/main/kotlin/org/dlang/liveimap/settings/AccountSettings.kt"
    lines = []
    for line in source.read_text().splitlines():
        if line.startswith("import "):
            lines.append(line)
        elif line.startswith("enum class ") or line.startswith("data class ") or line.startswith("class "):
            break
    return "\n".join(lines)


def get_expr(key):
    if key in JSON_EXPR:
        return "encodeJson(%s)" % JSON_EXPR[key]
    typ = field_types().get(key, "String")
    if typ == "List<Int>":
        return "encodeJson(intListJson(%s))" % key
    if typ == "List<String>":
        return "encodeJson(stringListJson(%s))" % key
    if typ in ("String", "Int", "Boolean", "Long"):
        return "%s.toString()" % key if typ != "String" else key
    return "%s.name" % key


def generated_ui(leaves):
    return ""


def _default_tree_path():
    return Path(__file__).resolve().parent / "src" / "main" / "assets" / "settings-tree.json"


def _default_strings_path(tree_path):
    return Path(tree_path).resolve().parents[1] / "res" / "values" / "strings.xml"


def _synthesized_english(folder):
    # Default --check has no hand-written strings.xml. Build the same file the build writes, in a temp dir.
    import importlib.util
    import tempfile

    spec = importlib.util.spec_from_file_location(
        "gen_english_for_check",
        Path(__file__).resolve().parent / "gen-english.py",
    )
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    res = Path(folder) / "res"
    kt = Path(folder) / "kt"
    mod.write_outputs(res, kt)
    return res / "values" / "strings.xml"


def update_display_bindings(tree_path=None, binding_path=None):
    # Repo bindings only. Same assignment align_display_english computes for the build.
    # Does not create or edit app/src/main/res/values/strings.xml.
    tree_path = _default_tree_path() if tree_path is None else Path(tree_path)
    if binding_path is None:
        binding_path = Path(__file__).resolve().parent / _BINDINGS_NAME
    binding_path = Path(binding_path)
    repo_strings = _default_strings_path(tree_path)
    existed = repo_strings.is_file()
    before = repo_strings.read_bytes() if existed else None
    import tempfile

    with tempfile.TemporaryDirectory() as folder:
        strings_path = _synthesized_english(folder)
        align_display_english(
            tree_path, strings_path, binding_path, write=False, write_bindings=True
        )
    if repo_strings.is_file() != existed or (repo_strings.read_bytes() if repo_strings.is_file() else None) != before:
        raise SettingsTreeError("display bindings update edited strings.xml")


def _slots_by_resource(bindings):
    found = {}
    if not isinstance(bindings, dict):
        return found
    for slot_id, name in bindings.items():
        if isinstance(slot_id, str) and isinstance(name, str):
            found.setdefault(name, []).append(slot_id)
    return found


def resource_literal_passes(name, slots_by_name):
    # Being in the generated resource table is not a pass. A template is not this scan.
    if "$" in name:
        return True
    if name in _ALWAYS_RESOURCE_NAMES:
        return True
    slots = slots_by_name.get(name) or []
    if not slots:
        return False
    return any(":summary" not in slot_id for slot_id in slots)


def screen_resource_failures(bindings, files):
    # files is (path, text). A literal with no $ fails when the name is missing or every slot id contains :summary.
    slots_by_name = _slots_by_resource(bindings)
    failures = []
    for path, text in files:
        for match in _RESOURCE_LITERAL.finditer(text):
            name = match.group(1)
            if resource_literal_passes(name, slots_by_name):
                continue
            failures.append("%s: %s" % (path, name))
    return failures


def _screen_source_files(tree):
    # app/src/main/assets/<tree> -> app/src/main and app/src/test. A fixture tree is not that layout.
    tree_path = Path(tree).resolve()
    try:
        src = tree_path.parents[2]
    except IndexError:
        return []
    app = src.parent
    if not (app / "gen-settings-tree.py").is_file():
        return []
    roots = [src / "main", src / "test"]
    if not all(root.is_dir() for root in roots):
        return []
    repo = app.parent
    files = []
    for root in roots:
        for path in sorted(root.rglob("*.kt")):
            shown = path.relative_to(repo).as_posix()
            files.append((shown, path.read_text(encoding="utf-8")))
    return files


def run_check(argv):
    # Same display and structure checks as the build. Writes nothing. Does not read locale files.
    if len(argv) > 3:
        raise SystemExit("usage: gen-settings-tree.py --check [tree.json [strings.xml [bindings.json]]]")
    tree = _default_tree_path() if not argv else Path(argv[0])
    explicit = len(argv) >= 2
    strings = Path(argv[1]) if explicit else _default_strings_path(tree)
    bindings = Path(__file__).resolve().parent / _BINDINGS_NAME if len(argv) < 3 else Path(argv[2])
    import tempfile

    holder = None
    try:
        if not explicit and not strings.is_file():
            holder = tempfile.TemporaryDirectory()
            strings = _synthesized_english(holder.name)
        align_display_english(tree, strings, bindings, write=False, report_new=True)
    finally:
        if holder is not None:
            holder.cleanup()
    loaded = json.loads(Path(bindings).read_text(encoding="utf-8"))
    failures = screen_resource_failures(loaded, _screen_source_files(tree))
    if failures:
        raise SettingsTreeError("\n".join(failures))


def main():
    if len(sys.argv) >= 2 and sys.argv[1] == "--upgrade":
        raise SystemExit("gen-settings-tree.py --upgrade is removed")
    if len(sys.argv) >= 2 and sys.argv[1] == "--check":
        try:
            run_check(sys.argv[2:])
        except SettingsTreeError as exc:
            sys.stderr.write(str(exc).rstrip() + "\n")
            raise SystemExit(1)
        print("settings-tree.json ok")
        return
    if len(sys.argv) >= 2 and sys.argv[1] == "--write-display-bindings":
        if len(sys.argv) != 2:
            raise SystemExit("usage: gen-settings-tree.py --write-display-bindings")
        try:
            update_display_bindings()
        except SettingsTreeError as exc:
            sys.stderr.write(str(exc).rstrip() + "\n")
            raise SystemExit(1)
        return
    if len(sys.argv) != 3:
        raise SystemExit("usage: gen-settings-tree.py <tree.json> <ktOut>")
    self_check()
    tree_path, kt_root = sys.argv[1:]
    try:
        raw = Path(tree_path).read_bytes()
        doc = parse_settings_text(raw)
        validate_doc(doc)
        stamp_scopes(doc)
        emit(doc, kt_root, raw, tree_path)
    except SettingsTreeError as exc:
        sys.stderr.write(str(exc).rstrip() + "\n")
        raise SystemExit(1)


ROOT_KEYS = {"sections"}
SECTION_KEYS = {"section", "title", "children", "summary"}
GROUP_KEYS = {
    "group", "title", "label", "header", "children", "summary", "visibleWhen", "enabledWhen",
    "description", "editor", "opens", "introWhen",
}
EDITOR_KEYS = {"editor", "opens", "title", "summary", "settings", "children", "label"}
NOTE_KEYS = {"text", "line", "visibleWhen", "size", "bold", "font"}
LEAF_KEYS = {
    "setting", "type", "default", "title", "summary", "choiceTitles", "choices",
    "min", "max", "minItems", "maxItems", "itemMin", "itemMax", "order", "many", "server", "derived",
    "pinerc", "pinercFormat", "visibleWhen", "enabledWhen", "titleWhen", "noteWhen",
    "format", "label", "nullable", "titleArgs", "hidden",
}


def self_check():
    samples = [
        ("[1,2,]", [1, 2]),
        ("[ 1 , 2 , ]", [1, 2]),
        ('{"bar":1,"baz":2,}', {"bar": 1, "baz": 2}),
        ('{ "bar" : 1 , "baz" : 2 , }', {"bar": 1, "baz": 2}),
        ("[]", []),
        ("{}", {}),
        ('{"a":[1,{"b":2,},],}', {"a": [1, {"b": 2}]}),
        ('{"note":"1,2,"}', {"note": "1,2,"}),
    ]
    for text, expected in samples:
        got = loads_settings_tree(text)
        if got != expected:
            raise SystemExit("trailing comma load failed: " + text)
    for bad in ("[,]", "[1,,2]", "{,}", '{"a":1,,}'):
        try:
            loads_settings_tree(bad)
        except json.JSONDecodeError:
            continue
        raise SystemExit("bad comma loaded: " + bad)
    try:
        loads_settings_tree("[1,2,] extra")
    except json.JSONDecodeError:
        pass
    else:
        raise SystemExit("trailing text loaded")
    _self_check_errors()
    _self_check_screen_resources()


def _extra(node, allowed):
    extra = [key for key in node.keys() if key not in allowed]
    if extra:
        _tree_fail(node, "extra key %s" % ", ".join(extra))


def stamp_scopes(doc):
    def walk(node, scope):
        if isinstance(node, list):
            for item in node:
                walk(item, scope)
            return
        if not isinstance(node, dict):
            return
        if "setting" in node and "type" in node:
            node["scope"] = scope
        for key in ("children", "settings"):
            kids = node.get(key)
            if isinstance(kids, list):
                for child in kids:
                    walk(child, scope)

    for section in doc["sections"]:
        for child in section.get("children") or []:
            walk(child, section["section"])


# Pasted into settings_group_<id>_title and `val <setting>`. A space, a hyphen, or a leading digit is illegal.
_IDENTIFIER = re.compile(r"[A-Za-z_][A-Za-z0-9_]*")


def _note_marked(node):
    return any(key in node for key in ("line", "size", "bold", "font", "visibleWhen"))


def _validate_note(node):
    _extra(node, NOTE_KEYS)
    has_text = "text" in node
    has_line = "line" in node
    if has_text and has_line:
        _tree_fail(node, "text and line")
    if not has_text and not has_line:
        _tree_fail(node, "missing text or line")
    if has_text:
        text = node.get("text")
        if not isinstance(text, str) or text == "":
            _tree_fail(node, "text %r" % (text,))
    if has_line and node.get("line") is not True:
        _tree_fail(node, "line %r" % (node.get("line"),))
    if "size" in node:
        size = node.get("size")
        if isinstance(size, bool) or not isinstance(size, int) or size < -2 or size > 2:
            _tree_fail(node, "size %r" % (size,))
    if "bold" in node and node.get("bold") is not True and node.get("bold") is not False:
        _tree_fail(node, "bold %r" % (node.get("bold"),))
    if "font" in node and node.get("font") not in ("serif", "monospace"):
        _tree_fail(node, "font %r" % (node.get("font"),))


def _reject_stray_notes(node, summary_item=False):
    # A summary case may be text. A note anywhere else is not a summary case.
    if isinstance(node, list):
        for item in node:
            _reject_stray_notes(item, summary_item)
        return
    if not isinstance(node, dict):
        return
    if _is_note(node) and (_note_marked(node) or not summary_item):
        _tree_fail(node, "note")
    for key, value in node.items():
        if isinstance(value, (dict, list)):
            _reject_stray_notes(value, key in ("summary", "introWhen"))


def _reject_nested_notes(node):
    for key, value in node.items():
        if key in ("children", "settings"):
            continue
        if isinstance(value, (dict, list)):
            _reject_stray_notes(value, key in ("summary", "introWhen"))


def validate_doc(doc):
    if not isinstance(doc, dict):
        raise SettingsTreeError("settings-tree.json: root")
    _extra(doc, ROOT_KEYS)
    sections = doc.get("sections")
    if not isinstance(sections, list) or not sections:
        raise SettingsTreeError("settings-tree.json: missing sections")
    seen = set()
    seen_sections = []

    def leaf(node, where):
        _extra(node, LEAF_KEYS)
        for required in ("setting", "type"):
            if required not in node:
                _tree_fail(node, "missing %s" % required)
        if node["type"] not in UNSTORED_TYPES and "default" not in node:
            _tree_fail(node, "missing default")
        allowed_types = {
            "bool", "either", "number", "choice", "text", "password", "folder", "mailbox",
            "checkServer", "clientCert", "pinerc", "settingsFile", "rules", "toolbar",
            "paneLayout", "swipe",
        }
        if node["type"] not in allowed_types:
            _tree_fail(node, "unknown type %r" % (node["type"],))
        if node.get("many") and node.get("order") not in ("user", "sorted", "increasing"):
            _tree_fail(node, "many without user, sorted, or increasing")
        if node.get("order") and not node.get("many"):
            _tree_fail(node, "order without many")
        key = node["setting"]
        if not isinstance(key, str) or not key:
            _tree_fail(node, "misspelt setting")
        if _IDENTIFIER.fullmatch(key) is None:
            _tree_fail(node, "setting %r is not an identifier" % (key,))
        if key in seen:
            _tree_fail(node, "duplicate setting")
        seen.add(key)
        if node["type"] == "Int" and node.get("choiceTitles"):
            _tree_fail(node, "choiceTitles")
        if "hidden" in node and node["hidden"] is not True and node["hidden"] is not False:
            _tree_fail(node, "hidden")

    def walk(node, where):
        if not isinstance(node, dict):
            raise SettingsTreeError("settings-tree.json: node %s" % where)
        if "section" in node:
            _tree_fail(node, "nested section")
        if _is_note(node.get("group")):
            _tree_fail(node, "note group")
        if _is_note(node.get("setting")):
            _tree_fail(node, "note setting")
        if _is_note(node):
            _validate_note(node)
            _reject_nested_notes(node)
            return
        if "setting" in node and "type" in node:
            leaf(node, where)
            _reject_nested_notes(node)
            return
        if "group" in node:
            _extra(node, GROUP_KEYS)
            group_id = node.get("group")
            if not isinstance(group_id, str) or _IDENTIFIER.fullmatch(group_id) is None:
                _tree_fail(node, "group %r is not an identifier" % (group_id,))
            if "children" not in node:
                _tree_fail(node, "missing children")
            for index, child in enumerate(node["children"]):
                walk(child, "%s/%s" % (node["group"], index))
            _reject_nested_notes(node)
            return
        if "editor" in node:
            _extra(node, EDITOR_KEYS)
            if "settings" in node:
                kids = node.get("settings")
                other = node.get("children")
            else:
                kids = node.get("children", [])
                other = None
            if not isinstance(kids, list):
                _tree_fail(node, "editor children")
            for index, child in enumerate(kids):
                walk(child, "%s/%s" % (node["editor"], index))
            if isinstance(other, list):
                _reject_stray_notes(other, False)
            _reject_nested_notes(node)
            return
        _tree_fail(node, "missing kind")

    for index, section in enumerate(sections):
        if not isinstance(section, dict):
            raise SettingsTreeError("settings-tree.json: section %s" % index)
        if _is_note(section):
            _tree_fail(section, "note")
        _extra(section, SECTION_KEYS)
        sid = section.get("section")
        if sid not in ("account", "ui"):
            _tree_fail(section, "section %s" % sid, ident=str(sid))
        if sid in seen_sections:
            _tree_fail(section, "duplicate section", ident=str(sid))
        seen_sections.append(sid)
        if "title" not in section or not isinstance(section.get("children"), list):
            _tree_fail(section, "missing section field", ident=str(sid))
        for child_index, child in enumerate(section["children"]):
            walk(child, "%s/%s" % (sid, child_index))
        _reject_nested_notes(section)
    if len(seen_sections) != 2 or set(seen_sections) != {"account", "ui"}:
        raise SettingsTreeError("settings-tree.json: sections")


def _self_check_screen_resources():
    bindings = {
        "group:g:summary/0:text": "only_summary",
        "leaf:leaf:title": "leaf_title",
        "leaf:when:titleWhen:title": "when_title",
        "group:g:summary/1:text": "shared_name",
        "leaf:shared:title": "shared_name",
    }
    summary = screen_resource_failures(bindings, [
        ("SummaryOnly.kt", 'SettingsTreeGenerated.resource("only_summary")\n'),
    ])
    if summary != ["SummaryOnly.kt: only_summary"]:
        raise SystemExit("summary-only literal: " + str(summary))
    leaf = screen_resource_failures(bindings, [
        ("LeafTitle.kt", 'SettingsTreeGenerated.resource("leaf_title")\n'),
    ])
    if leaf:
        raise SystemExit("leaf-title literal failed: " + str(leaf))
    when = screen_resource_failures(bindings, [
        ("When.kt", 'SettingsTreeGenerated.resource("when_title")\n'),
    ])
    if when:
        raise SystemExit("titleWhen literal failed: " + str(when))
    skipped = screen_resource_failures(bindings, [
        (
            "Skip.kt",
            'SettingsTreeGenerated.resource("settings_group_${id}_title")\n'
            "SettingsTreeGenerated.resource(piece.name)\n"
            "summaryText(piece)\n",
        ),
    ])
    if skipped:
        raise SystemExit("template or dynamic literal was scanned: " + str(skipped))
    missing = screen_resource_failures(bindings, [
        ("Missing.kt", 'SettingsTreeGenerated.resource("not_a_slot")\n'),
    ])
    if missing != ["Missing.kt: not_a_slot"]:
        raise SystemExit("missing literal: " + str(missing))
    always = screen_resource_failures({}, [
        ("Always.kt", 'SettingsTreeGenerated.resource("settings_group_server_title")\n'),
    ])
    if always:
        raise SystemExit("hardcoded name failed: " + str(always))
    both = screen_resource_failures(bindings, [
        ("Shared.kt", 'SettingsTreeGenerated.resource("shared_name")\n'),
    ])
    if both:
        raise SystemExit("leaf plus summary literal failed: " + str(both))


def _self_check_errors():
    import json as json_mod
    import subprocess
    import tempfile

    bad = "{\n  \"sections\": [,\n}\n"
    try:
        parse_settings_text(bad)
    except SettingsTreeError as exc:
        message = str(exc)
        if "JSON syntax error" not in message or ":2:" not in message:
            raise SystemExit("syntax line: " + message)
    else:
        raise SystemExit("syntax error was not raised")

    def line_of(text, needle):
        for number, line in enumerate(text.splitlines(), 1):
            if needle in line:
                return number
        raise SystemExit("missing " + needle)

    def resources(pairs):
        body = ["<resources>"]
        for name, value in pairs:
            body.append('    <string name="%s">%s</string>' % (name, value))
        body.append("</resources>")
        return "\n".join(body) + "\n"

    def expect_rule(text, rule):
        number = line_of(text, '"setting"')
        try:
            validate_doc(parse_settings_text(text))
        except SettingsTreeError as exc:
            message = str(exc)
        else:
            raise SystemExit("structure passed: " + rule)
        if "settings-tree.json:%d:" % number not in message:
            raise SystemExit("line missing for %s: %s" % (rule, message))
        if " s:" not in message and ": s:" not in message:
            raise SystemExit("id missing for %s: %s" % (rule, message))
        if rule not in message:
            raise SystemExit("rule missing for %s: %s" % (rule, message))
        if "setting 's'" not in message or "title 'T'" not in message:
            raise SystemExit("own keys missing for %s: %s" % (rule, message))
        if "children" in message:
            raise SystemExit("dumped children for %s: %s" % (rule, message))
        return message

    def leaf_doc(leaf):
        return "\n".join([
            "{",
            '  "sections": [',
            '    {"section": "account", "title": "Account", "children": [',
            "      " + leaf,
            "    ]},",
            '    {"section": "ui", "title": "UI", "children": []}',
            "  ]",
            "}",
        ]) + "\n"

    expect_rule(
        leaf_doc('{"setting": "s", "type": "nope", "default": "", "title": "T"}'),
        "unknown type",
    )
    expect_rule(
        leaf_doc('{"setting": "s", "type": "text", "default": "", "title": "T", "order": "user"}'),
        "order without many",
    )
    expect_rule(
        leaf_doc('{"setting": "s", "type": "text", "default": "", "title": "T", "many": true}'),
        "many without user, sorted, or increasing",
    )
    expect_rule(
        leaf_doc('{"setting": "s", "type": "text", "default": "", "title": "T", "bogus": 1}'),
        "extra key bogus",
    )
    expect_rule(
        leaf_doc('{"setting": "s", "type": "text", "title": "T"}'),
        "missing default",
    )

    group_extra = "\n".join([
        "{",
        '  "sections": [',
        '    {"section": "account", "title": "Account", "children": [',
        '      {"group": "g", "title": "T", "bogus": true, "children": [{"setting": "CHILDTOKEN", "type": "text", "default": "", "title": "HiddenChild"}]}',
        "    ]},",
        '    {"section": "ui", "title": "UI", "children": []}',
        "  ]",
        "}",
    ]) + "\n"
    try:
        validate_doc(parse_settings_text(group_extra))
    except SettingsTreeError as exc:
        message = str(exc)
    else:
        raise SystemExit("group extra key passed")
    if "CHILDTOKEN" in message or "HiddenChild" in message or "children" in message:
        raise SystemExit("group failure dumped children: " + message)
    if "extra key bogus" not in message or "settings-tree.json:%d:" % line_of(group_extra, '"group"') not in message:
        raise SystemExit("group extra key: " + message)

    bare_text = "\n".join([
        "{",
        '  "sections": [',
        '    {"section": "account", "title": "Account", "children": [',
        '      {"group": "onlyKeys", "title": "Only Keys", "children": []}',
        "    ]},",
        '    {"section": "ui", "title": "UI", "children": []}',
        "  ]",
        "}",
    ]) + "\n"
    bare_line = line_of(bare_text, '"group"')
    bare = parse_settings_text(bare_text)
    validate_doc(bare)
    node = bare["sections"][0]["children"][0]
    if set(node.keys()) != {"group", "title", "children"}:
        raise SystemExit("bare group keys")
    if (node.get("label") or node.get("title")) != "Only Keys":
        raise SystemExit("label default")
    if (node.get("header") or "label") != "label":
        raise SystemExit("header default")

    def placed(text, pairs, bindings, write):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            tree = root / "tree.json"
            strings = root / "strings.xml"
            bind = root / "bindings.json"
            tree.write_text(text, encoding="utf-8")
            strings.write_text(resources(pairs), encoding="utf-8")
            bind.write_text(json_mod.dumps(bindings, indent=2, sort_keys=True) + "\n", encoding="utf-8")
            before = sorted((path.name, path.read_bytes()) for path in root.iterdir())
            try:
                names = align_display_english(tree, strings, bind, write=write)
            except SettingsTreeError as exc:
                after = sorted((path.name, path.read_bytes()) for path in root.iterdir())
                if before != after:
                    raise SystemExit("failure wrote a file")
                return str(exc), None, strings.read_text(encoding="utf-8")
            after = sorted((path.name, path.read_bytes()) for path in root.iterdir())
            if not write and before != after:
                raise SystemExit("--check wrote a file")
            return None, names, strings.read_text(encoding="utf-8")

    sections = [
        ("section_account", "Account"),
        ("section_ui", "UI"),
    ]
    section_bindings = {
        "section:account:title": "section_account",
        "section:ui:title": "section_ui",
    }
    missing, missing_names, missing_text = placed(bare_text, sections, section_bindings, False)
    if missing is not None:
        raise SystemExit("missing group resource failed: " + missing)
    if "settings_group_onlyKeys_title" not in missing_names:
        raise SystemExit("missing group did not resolve: " + str(sorted(missing_names)))
    if "settings_group_onlyKeys_title" in missing_text:
        raise SystemExit("missing group wrote the string when write is false")

    created, created_names, created_text = placed(bare_text, sections, section_bindings, True)
    if created is not None or "settings_group_onlyKeys_title" not in created_names:
        raise SystemExit("missing group write failed: " + str(created))
    if '<string name="settings_group_onlyKeys_title">Only Keys</string>' not in created_text:
        raise SystemExit("missing group string was not stored")

    differed, _, _ = placed(
        bare_text,
        sections + [("settings_group_onlyKeys_title", "Other Title")],
        section_bindings,
        False,
    )
    if differed is None or "onlyKeys" not in differed or "settings-tree.json:%d:" % bare_line not in differed:
        raise SystemExit("differed group: " + str(differed))
    if "'Only Keys'" not in differed or "'Other Title'" not in differed:
        raise SystemExit("differed group quotes: " + differed)
    if "children" in differed or "label" in differed or "header" in differed:
        raise SystemExit("differed group mentions label, header, or children: " + differed)

    passed, passed_names, _ = placed(
        bare_text,
        sections + [("settings_group_onlyKeys_title", "Only Keys")],
        dict(section_bindings, **{"group:onlyKeys:title": "settings_group_onlyKeys_title"}),
        False,
    )
    if passed is not None or "settings_group_onlyKeys_title" not in passed_names:
        raise SystemExit("bare group should pass: " + str(passed))

    name_text = "\n".join([
        "{",
        '  "sections": [',
        '    {"section": "account", "title": "Account", "children": [',
        '      {"group": "g", "title": "Group", "children": [',
        '        {"setting": "leaf", "type": "choice", "default": "A", "title": "Name", "choices": ["A"], "choiceTitles": {"A": "Name"}, "summary": [{"text": "Name"}]}',
        "      ]}",
        "    ]},",
        '    {"section": "ui", "title": "UI", "children": []}',
        "  ]",
        "}",
    ]) + "\n"
    name_pairs = sections + [
        ("drawer_name", "Name"),
        ("index_search_name", "Name"),
        ("settings_group_g_title", "Group"),
        ("settings_leaf_title", "Old"),
        ("settings_leaf_choice", "Old choice"),
        ("settings_leaf_summary", "Old summary"),
    ]
    name_bindings = dict(section_bindings, **{
        "group:g:title": "settings_group_g_title",
        "leaf:leaf:title": "settings_leaf_title",
        "leaf:leaf:choice:A": "settings_leaf_choice",
        "leaf:leaf:summary/0:text": "settings_leaf_summary",
    })
    dry, dry_names, dry_text = placed(name_text, name_pairs, name_bindings, False)
    if dry is not None:
        raise SystemExit("repeated title failed: " + dry)
    for kept in ("settings_leaf_title", "settings_leaf_choice", "settings_leaf_summary"):
        if kept not in dry_names:
            raise SystemExit("leaf lost its resource: " + str(sorted(dry_names)))
    if "drawer_name" in dry_names or "index_search_name" in dry_names:
        raise SystemExit("repeated title retargeted: " + str(sorted(dry_names)))
    if ">Old</string>" not in dry_text or ">Name</string>" not in dry_text:
        raise SystemExit("dry run wrote strings")
    wrote, wrote_names, wrote_text = placed(name_text, name_pairs, name_bindings, True)
    if wrote is not None:
        raise SystemExit("repeated title write failed: " + wrote)
    for snippet in (
        '<string name="drawer_name">Name</string>',
        '<string name="index_search_name">Name</string>',
        '<string name="settings_leaf_title">Name</string>',
        '<string name="settings_leaf_choice">Name</string>',
        '<string name="settings_leaf_summary">Name</string>',
    ):
        if snippet not in wrote_text:
            raise SystemExit("repeated title strings: missing " + snippet)
    if "drawer_name" in wrote_names or "index_search_name" in wrote_names:
        raise SystemExit("write retargeted")

    with tempfile.TemporaryDirectory() as folder:
        root = Path(folder)
        tree = root / "tree.json"
        strings = root / "strings.xml"
        bind = root / "bindings.json"
        tree.write_text(bare_text, encoding="utf-8")
        strings.write_text(resources(sections), encoding="utf-8")
        bind.write_text(json_mod.dumps(section_bindings, indent=2, sort_keys=True) + "\n", encoding="utf-8")
        before_bind = bind.read_bytes()
        align_display_english(tree, strings, bind, write=True, write_bindings=False)
        if bind.read_bytes() != before_bind:
            raise SystemExit("write_bindings false wrote bindings")
        if "settings_group_onlyKeys_title" not in strings.read_text(encoding="utf-8"):
            raise SystemExit("write_bindings false skipped the string")

    script = str(Path(__file__).resolve())
    default_strings = _default_strings_path(_default_tree_path())
    repo_strings = default_strings.read_bytes() if default_strings.is_file() else None
    repo_bindings = (Path(__file__).resolve().parent / _BINDINGS_NAME).read_bytes()

    def run_cli(folder, text, pairs, bindings):
        root = Path(folder)
        tree = root / "tree.json"
        strings = root / "strings.xml"
        bind = root / "bindings.json"
        tree.write_text(text, encoding="utf-8")
        strings.write_text(resources(pairs), encoding="utf-8")
        bind.write_text(json_mod.dumps(bindings) + "\n", encoding="utf-8")
        before = sorted((path.name, path.read_bytes()) for path in root.iterdir())
        proc = subprocess.run(
            [sys.executable, script, "--check", str(tree), str(strings), str(bind)],
            capture_output=True,
            text=True,
            env=dict(os.environ, PYTHONDONTWRITEBYTECODE="1"),
        )
        after = sorted((path.name, path.read_bytes()) for path in root.iterdir())
        if before != after:
            raise SystemExit("--check wrote " + folder)
        now_strings = default_strings.read_bytes() if default_strings.is_file() else None
        if repo_strings != now_strings:
            raise SystemExit("--check wrote strings.xml")
        if repo_bindings != (Path(__file__).resolve().parent / _BINDINGS_NAME).read_bytes():
            raise SystemExit("--check wrote bindings")
        return proc

    with tempfile.TemporaryDirectory() as folder:
        proc = run_cli(folder, bare_text, sections, section_bindings)
        if proc.returncode != 0:
            raise SystemExit("check exit %s %s" % (proc.returncode, proc.stderr))
        if "settings_group_onlyKeys_title" not in proc.stdout:
            raise SystemExit("check stdout: " + proc.stdout)
        if "label" in proc.stdout or "header" in proc.stdout or "label" in proc.stderr or "header" in proc.stderr:
            raise SystemExit("check mentions label or header: " + proc.stdout + proc.stderr)
    with tempfile.TemporaryDirectory() as folder:
        proc = run_cli(
            folder,
            bare_text,
            sections + [("settings_group_onlyKeys_title", "Only Keys")],
            dict(section_bindings, **{"group:onlyKeys:title": "settings_group_onlyKeys_title"}),
        )
        if proc.returncode != 0:
            raise SystemExit("check ok failed: " + proc.stderr + proc.stdout)

    def note_tree(account_children, ui_children="[]"):
        return "\n".join([
            "{",
            '  "sections": [',
            '    {"section": "account", "title": "Account", "children": [',
            "      " + account_children,
            "    ]},",
            '    {"section": "ui", "title": "UI", "children": %s}' % ui_children,
            "  ]",
            "}",
        ]) + "\n"

    def expect_note(child, field, value):
        try:
            validate_doc(parse_settings_text(note_tree(child)))
        except SettingsTreeError as exc:
            message = str(exc)
        else:
            raise SystemExit("note passed: " + child)
        if field not in message or value not in message:
            raise SystemExit("note %s %s: %s" % (field, value, message))

    validate_doc(parse_settings_text(note_tree(
        '{"text": "Hello note", "size": -2, "bold": true, "font": "serif", "visibleWhen": {"setting": "imapHost", "empty": true}},'
        ' {"line": true},'
        ' {"editor": "rules", "opens": "screen", "settings": [{"text": "Hello note", "font": "monospace"}, {"line": true}]}'
    )))
    expect_note('{"text": "Hello note", "size": 9}', "size", "9")
    expect_note('{"text": "Hello note", "size": 1.5}', "size", "1.5")
    expect_note('{"text": "Hello note", "size": true}', "size", "True")
    expect_note('{"text": "Hello note", "bold": "yes"}', "bold", "yes")
    expect_note('{"text": "Hello note", "font": "comic"}', "font", "comic")
    expect_note('{"line": false}', "line", "False")
    expect_note('{"text": "Hello note", "line": true}', "text and line", "text and line")
    expect_note('{"bold": true}', "missing kind", "missing kind")
    try:
        validate_doc(parse_settings_text(note_tree(
            '{"group": {"text": "Nope"}, "title": "T", "children": []}'
        )))
    except SettingsTreeError as exc:
        if "note group" not in str(exc):
            raise SystemExit("note group: " + str(exc))
    else:
        raise SystemExit("note group passed")
    try:
        validate_doc(parse_settings_text(note_tree(
            '{"setting": {"line": true}, "type": "text", "default": "", "title": "T"}'
        )))
    except SettingsTreeError as exc:
        if "note setting" not in str(exc):
            raise SystemExit("note setting: " + str(exc))
    else:
        raise SystemExit("note setting passed")
    try:
        validate_doc(parse_settings_text(note_tree(
            '{"group": "g", "title": "T", "children": [], "summary": [{"line": true}]}'
        )))
    except SettingsTreeError as exc:
        if "note" not in str(exc):
            raise SystemExit("summary line: " + str(exc))
    else:
        raise SystemExit("summary line passed")

    moved = note_tree(
        '{"text": "Hello note", "size": 1, "bold": false, "font": "monospace"}',
        '[{"group": "g", "title": "Group", "children": [{"text": "Hello note"}, {"line": true}]}]',
    )
    slots = [slot["id"] for slot in _slot_list(parse_settings_text(moved)) if slot["role"] == "note"]
    if slots != ["Hello note"]:
        raise SystemExit("note slot id: " + str(slots))
    note_pairs = sections + [
        ("hello_note", "Hello note"),
        ("settings_group_g_title", "Group"),
    ]
    note_bindings = dict(section_bindings, **{
        "Hello note": "hello_note",
        "group:g:title": "settings_group_g_title",
    })
    noted, noted_names, _ = placed(moved, note_pairs, note_bindings, False)
    if noted is not None or "hello_note" not in noted_names:
        raise SystemExit("note resource: " + str(noted) + " " + str(noted_names))
    parked = note_tree('{"group": "g", "title": "Group", "children": [{"line": true}, {"text": "Hello note", "bold": true}]}')
    parked_ok, parked_names, _ = placed(parked, note_pairs, note_bindings, False)
    if parked_ok is not None or "hello_note" not in parked_names:
        raise SystemExit("moved note resource: " + str(parked_ok) + " " + str(parked_names))


def kt_json(value):
    if isinstance(value, bool):
        return "JsonValue.Bool(%s)" % ("true" if value else "false")
    if isinstance(value, int):
        return "JsonValue.Num(%sL)" % value
    if isinstance(value, str):
        return "JsonValue.Str(%s)" % kt_string(value)
    if value is None:
        return "JsonValue.Null"
    if isinstance(value, list):
        if not value:
            return "JsonValue.Arr(emptyList())"
        return "JsonValue.Arr(listOf(%s))" % ", ".join(kt_json(item) for item in value)
    if isinstance(value, dict):
        if not value:
            return "JsonValue.Obj(emptyMap())"
        parts = ", ".join("%s to %s" % (kt_string(key), kt_json(item)) for key, item in value.items())
        return "JsonValue.Obj(mapOf(%s))" % parts
    raise SystemExit("json value")


def kt_json_list(items):
    if not items:
        return "emptyList()"
    return "listOf(%s)" % ", ".join(kt_json(item) for item in items)


def kt_opt_str(node, name):
    value = node.get(name)
    if not isinstance(value, str) or value == "":
        return "null"
    return kt_string(value)


def kt_opt_long(node, name):
    if name not in node or node[name] is None:
        return "null"
    return "%sL" % int(node[name])


def kt_leaf(leaf):
    choices = leaf.get("choices")
    if choices is None:
        choices_kt = "null"
    else:
        shown = []
        for item in choices:
            shown.append(kt_string(item if isinstance(item, str) else str(item)))
        choices_kt = "listOf(%s)" % ", ".join(shown)
    titles = leaf.get("choiceTitles") or {}
    if titles:
        titles_kt = "mapOf(%s)" % ", ".join(
            "%s to %s" % (kt_string(key), kt_string(value)) for key, value in titles.items()
        )
    else:
        titles_kt = "emptyMap()"
    visible = "null"
    if "visibleWhen" in leaf:
        visible = 'parseCondition(%s, "visibleWhen")' % kt_json(leaf["visibleWhen"])
    enabled = "null"
    if "enabledWhen" in leaf:
        enabled = 'parseCondition(%s, "enabledWhen")' % kt_json(leaf["enabledWhen"])
    summary = leaf.get("summary")
    summary_kt = kt_string(summary) if isinstance(summary, str) else "null"
    return "\n".join([
        "TreeLeaf(",
        "setting = %s," % kt_string(leaf["setting"]),
        "typeName = %s," % kt_string(leaf.get("type") or ""),
        "scopeName = %s," % kt_string(leaf.get("scope") or ""),
        "kind = %s," % kt_string(leaf.get("type") or ""),
        "many = %s," % ("true" if leaf.get("many") else "false"),
        "default = %s," % kt_json(leaf.get("default")),
        "title = %s," % kt_string(leaf.get("title") or ""),
        "summary = %s," % summary_kt,
        "choiceTitles = %s," % titles_kt,
        "choices = %s," % choices_kt,
        "min = %s," % kt_opt_long(leaf, "min"),
        "max = %s," % kt_opt_long(leaf, "max"),
        "minItems = %s," % kt_opt_long(leaf, "minItems"),
        "maxItems = %s," % kt_opt_long(leaf, "maxItems"),
        "itemMin = %s," % kt_opt_long(leaf, "itemMin"),
        "itemMax = %s," % kt_opt_long(leaf, "itemMax"),
        "order = %s," % kt_opt_str(leaf, "order"),
        "server = %s," % ("true" if leaf.get("server") else "false"),
        "derived = %s," % ("true" if leaf.get("derived") else "false"),
        "pinerc = %s," % kt_opt_str(leaf, "pinerc"),
        "pinercFormat = %s," % kt_opt_str(leaf, "pinercFormat"),
        "visibleWhen = %s," % visible,
        "enabledWhen = %s," % enabled,
        "editor = %s," % kt_opt_str(leaf, "editor"),
        "opens = %s," % kt_opt_str(leaf, "opens"),
        "hidden = %s," % ("true" if leaf.get("hidden") is True else "false"),
        ")",
    ])


def kt_note(node):
    line = node.get("line") is True
    text = node.get("text") if isinstance(node.get("text"), str) else ""
    stored = node.get("_note_sentence")
    if isinstance(stored, str):
        english = stored
    elif line:
        english = ""
    else:
        english = text
    size = node.get("size", 0)
    if isinstance(size, bool) or not isinstance(size, int):
        size = 0
    font = node.get("font")
    font_kt = kt_string(font) if font in ("serif", "monospace") else "null"
    visible = "null"
    if "visibleWhen" in node:
        visible = 'parseCondition(%s, "visibleWhen")' % kt_json(node["visibleWhen"])
    return (
        "TreeNode.Note(text = %s, english = %s, line = %s, size = %s, bold = %s, font = %s, visibleWhen = %s)"
        % (
            kt_string(text),
            kt_string(english),
            "true" if line else "false",
            int(size),
            "true" if node.get("bold") is True else "false",
            font_kt,
            visible,
        )
    )


def install_kotlin(doc):
    functions = []
    seq = [0]

    def fname(prefix):
        seq[0] += 1
        safe = "".join(ch if ch.isalnum() else "_" for ch in prefix)
        return "tree_%s_%s" % (safe, seq[0])

    def emit_node(node):
        if _is_note(node):
            return kt_note(node)
        if "setting" in node:
            return "TreeNode.Leaf(%s)" % kt_leaf(node)
        if "section" in node:
            name = fname(node.get("section") or "section")
            kids = ",\n".join(emit_node(child) for child in node.get("children") or [])
            functions.append(
                "private fun %s(): TreeNode = TreeNode.Page(%s, %s, listOf(\n%s\n), %s)\n"
                % (name, kt_string(node.get("section") or ""), kt_string(node.get("title") or ""), kids or "", kt_json_list(node.get("summary") or []))
            )
            return "%s()" % name
        if "group" in node:
            name = fname(node.get("group") or "group")
            kids = ",\n".join(emit_node(child) for child in node.get("children") or [])
            visible = "null"
            if "visibleWhen" in node:
                visible = 'parseCondition(%s, "visibleWhen")' % kt_json(node["visibleWhen"])
            functions.append("\n".join([
                "private fun %s(): TreeNode = TreeNode.Group(" % name,
                "id = %s," % kt_string(node.get("group") or ""),
                "title = %s," % kt_string(node.get("label") or node.get("title") or ""),
                "resource = %s," % kt_string(node.get("title") or ""),
                "header = %s," % kt_string(node.get("header") or "label"),
                "description = %s," % kt_opt_str(node, "description"),
                "children = listOf(\n%s\n)," % kids,
                "summary = %s," % kt_json_list(node.get("summary") or []),
                "visibleWhen = %s," % visible,
                "editor = %s," % kt_opt_str(node, "editor"),
                "opens = %s," % kt_opt_str(node, "opens"),
                "introWhen = %s," % kt_json_list(node.get("introWhen") or []),
                ")",
                "",
            ]))
            return "%s()" % name
        if "editor" in node:
            name = fname(node.get("editor") or "editor")
            kids = node.get("settings", node.get("children", []))
            body = ",\n".join(emit_node(child) for child in kids)
            functions.append(
                "private fun %s(): TreeNode = TreeNode.Editor(%s, %s, %s, listOf(\n%s\n), %s)\n"
                % (
                    name,
                    kt_string(node.get("editor") or ""),
                    kt_string(node.get("opens") or ""),
                    kt_string(node.get("title") or ""),
                    body,
                    kt_json_list(node.get("summary") or []),
                )
            )
            return "%s()" % name
        raise SystemExit("install node")

    section_calls = ", ".join(emit_node(section) for section in doc["sections"])
    head = "\n".join([
        "internal fun installGeneratedSettings() {",
        "    installBuiltTree(",
        "        listOf(%s)," % section_calls,
        "    )",
        "}",
        "",
    ])
    return head + "\n" + "\n".join(functions)


if __name__ == "__main__":
    main()
