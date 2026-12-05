"""Tests for check_anchors.py. Run with: python3 -m unittest discover -s tools/docs-site"""

import io
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_anchors  # noqa: E402


def site(pages):
    tmp = tempfile.TemporaryDirectory()
    for name, text in pages.items():
        (Path(tmp.name) / name).write_text(text)
    return tmp


class LinksTest(unittest.TestCase):
    def test_ids(self):
        self.assertEqual(check_anchors.ids_in('<h2 id="a">A</h2><p id="b-c">'), {"a", "b-c"})

    def test_a_link_to_another_page_with_a_fragment(self):
        self.assertEqual(check_anchors.internal_links(' <a href="tables.html#textures">'), [("tables.html", "textures")])

    def test_a_link_within_the_page(self):
        self.assertEqual(check_anchors.internal_links(' <a href="#x">'), [("", "x")])

    def test_entities_and_escapes_are_decoded(self):
        self.assertEqual(check_anchors.internal_links(' <a href="a.html#x%2Dy&amp;">'), [("a.html", "x-y&")])

    def test_links_that_leave_the_pages_are_not_checked(self):
        text = (' <a href="https://example.org/#x"> <a href="../design/p.html#y">'
                ' <a href="_/css/site.css#z"> <a href="/abs#w"> <a href="sub/p.html#v"> <a href="plain.html">')
        self.assertEqual(check_anchors.internal_links(text), [])


class BrokenAnchorsTest(unittest.TestCase):
    def test_every_anchor_found(self):
        with site({"a.html": '<h2 id="one"></h2> <a href="b.html#two"> <a href="#one">',
                   "b.html": '<h2 id="two"></h2>'}) as root:
            self.assertEqual(check_anchors.broken_anchors(Path(root)), [])

    def test_a_missing_anchor(self):
        with site({"a.html": ' <a href="b.html#gone">', "b.html": '<h2 id="two"></h2>'}) as root:
            self.assertEqual(check_anchors.broken_anchors(Path(root)), ["a.html: b.html#gone — no such anchor"])

    def test_a_missing_page(self):
        with site({"a.html": ' <a href="c.html#x">'}) as root:
            self.assertEqual(check_anchors.broken_anchors(Path(root)), ["a.html: c.html#x — no such page"])

    def test_main_passes_a_clean_site(self):
        with site({"a.html": '<h2 id="x"></h2> <a href="#x">'}) as root:
            with redirect_stdout(io.StringIO()) as said:
                self.assertEqual(check_anchors.main(["check_anchors.py", root]), 0)
            self.assertIn("1 pages", said.getvalue())

    def test_main_fails_a_broken_site(self):
        with site({"a.html": ' <a href="#x">'}) as root:
            with redirect_stderr(io.StringIO()) as said:
                self.assertEqual(check_anchors.main(["check_anchors.py", root]), 1)
            self.assertIn("a.html#x", said.getvalue())

    def test_main_wants_its_argument(self):
        with redirect_stderr(io.StringIO()):
            self.assertEqual(check_anchors.main(["check_anchors.py"]), 2)


if __name__ == "__main__":
    unittest.main()
