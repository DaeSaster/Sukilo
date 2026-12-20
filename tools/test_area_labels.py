"""Exercise label changes without credentials or a live repository."""
import json
import unittest
from unittest.mock import call, patch

from area_labels import LABELS, sync_labels, title_labels


class TitleTests(unittest.TestCase):
    def test_each_area(self):
        for area, label in LABELS.items():
            with self.subTest(area=area):
                self.assertEqual(title_labels(f"[{area}] Show the change"), {label})

    def test_several_areas_and_pesos(self):
        expected = {"area: frontend", "area: logic"}
        for gap in (" ", ""):
            self.assertEqual(title_labels(f"[Frontend]{gap}[Logic] Show ₱70 for ¼ kg"), expected)

    def test_invalid_titles(self):
        for title in ("", "Fix checkout", "[UI] Show cash", "[Logic]", "[Tests]  ",
                      "[Docs] [Docs] Update the guide", "[Docs] [Unknown] Update",
                      "[Logic]No space", "fix(pos): fix cash", "[Logic] fix(pos): fix cash"):
            with self.subTest(title=title), self.assertRaises(ValueError):
                title_labels(title)


@patch("area_labels.api")
class SyncTests(unittest.TestCase):
    def test_issue_keeps_type_and_replaces_only_managed_area(self, api):
        api.return_value = json.dumps({
            "title": "[Build] Launch the first debug APK",
            "labels": [{"name": "task"}, {"name": "area: ci"}],
        })
        sync_labels("owner/repo", 1, issue=True)
        self.assertEqual(api.call_args_list, [
            call("repos/owner/repo/issues/1"),
            call("repos/owner/repo/issues/1/labels", "--method", "POST", "-f", "labels[]=area: build"),
            call("repos/owner/repo/issues/1/labels/area%3A%20ci", "--method", "DELETE"),
        ])

    def test_open_adds_both_areas_together(self, api):
        api.return_value = json.dumps({"title": "[CI] [Docs] PRs get area labels", "labels": []})
        sync_labels("owner/repo", 7)
        self.assertEqual(api.call_args_list, [
            call("repos/owner/repo/pulls/7"),
            call("repos/owner/repo/issues/7/labels", "--method", "POST",
                 "-f", "labels[]=area: ci", "-f", "labels[]=area: docs"),
        ])

    def test_rename_keeps_manual_labels(self, api):
        api.return_value = json.dumps({
            "title": "[Logic] [Database] Keep the original ₱100 receipt",
            "labels": [{"name": name} for name in ("area: frontend", "area: logic", "bug", "area: custom")],
        })
        sync_labels("owner/repo", 7)
        self.assertEqual(api.call_args_list, [
            call("repos/owner/repo/pulls/7"),
            call("repos/owner/repo/issues/7/labels", "--method", "POST", "-f", "labels[]=area: database"),
            call("repos/owner/repo/issues/7/labels/area%3A%20frontend", "--method", "DELETE"),
        ])

    def test_rerun_has_no_writes(self, api):
        api.return_value = json.dumps({"title": "[CI] Check titles", "labels": [{"name": "area: ci"}]})
        sync_labels("owner/repo", 7)
        api.assert_called_once_with("repos/owner/repo/pulls/7")

    def test_invalid_title_has_no_writes(self, api):
        api.return_value = json.dumps({"title": "Missing prefix", "labels": [{"name": "area: docs"}]})
        with self.assertRaises(ValueError):
            sync_labels("owner/repo", 7)
        api.assert_called_once_with("repos/owner/repo/pulls/7")
