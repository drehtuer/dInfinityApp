"""Tests for assemble.py. Run with: python3 -m unittest discover -s tools/docs-site"""

import io
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import assemble  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
BLOB = "https://github.com/drehtuer/dInfinityApp/blob"
TREE = "https://github.com/drehtuer/dInfinityApp/tree"


def rewrite(source, target, macro="link:", ref="main"):
    return assemble.rewrite_target(source, macro, target, ref, ROOT)


class PagesTest(unittest.TestCase):
    def test_every_page_source_exists(self):
        for source in assemble.PAGES:
            self.assertTrue((ROOT / source).is_file(), source)

    def test_the_readme_is_the_start_page(self):
        self.assertEqual(assemble.page_for("README.adoc"), "index.adoc")

    def test_a_document_in_docs_keeps_its_name(self):
        self.assertEqual(assemble.page_for("docs/architecture.adoc"), "architecture.adoc")

    def test_a_capabilitys_design_is_named_for_the_capability(self):
        self.assertEqual(assemble.page_for("openspec/specs/tables/design.adoc"), "tables.adoc")

    def test_a_capabilitys_requirements_have_their_own_page(self):
        self.assertEqual(assemble.page_for("openspec/specs/tables/spec.md"), "tables-requirements.adoc")

    def test_other_files_in_a_capability_or_a_change_are_not_pages(self):
        self.assertIsNone(assemble.page_for("openspec/specs/tables/notes.adoc"))
        self.assertIsNone(assemble.page_for("openspec/changes/x/proposal.md"))

    def test_capabilities_come_in_navigation_order_then_by_name(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for capability in ("zebra", "tables", "dice-notation"):
                (root / "openspec" / "specs" / capability).mkdir(parents=True)
                (root / "openspec" / "specs" / capability / "spec.md").write_text("# x\n")
            self.assertEqual(assemble.capabilities(root), ["dice-notation", "tables", "zebra"])

    def test_a_capability_is_titled_by_its_design_or_its_name(self):
        self.assertEqual(assemble.capability_title(ROOT, "tables"), "Tables")
        self.assertEqual(assemble.capability_title(ROOT, "no-such-thing"), "No such thing")

    def test_a_folder_readme_is_named_for_its_folder(self):
        self.assertEqual(assemble.page_for("design/README.adoc"), "design.adoc")

    def test_anything_else_is_not_a_page(self):
        self.assertIsNone(assemble.page_for("SECURITY.md"))


class ResolveTest(unittest.TestCase):
    def test_a_sibling(self):
        self.assertEqual(assemble.resolve("docs/a.adoc", "b.adoc#x"), ("docs/b.adoc", "x"))

    def test_a_parent(self):
        self.assertEqual(assemble.resolve("docs/a.adoc", "../README.adoc"), ("README.adoc", ""))

    def test_an_anchor_alone_is_the_same_document(self):
        self.assertEqual(assemble.resolve("docs/a.adoc", "#x"), ("docs/a.adoc", "x"))

    def test_the_repository_root(self):
        self.assertEqual(assemble.resolve("docs/a.adoc", "../"), ("", ""))


class RewriteTargetTest(unittest.TestCase):
    def test_a_document_becomes_an_xref_with_its_anchor(self):
        self.assertEqual(rewrite("README.adoc", "docs/architecture.adoc#key-decisions-log", "xref:"),
                         ("xref:", "architecture.adoc#key-decisions-log"))

    def test_a_document_in_another_folder(self):
        self.assertEqual(rewrite("docs/architecture.adoc", "../design/README.adoc", "xref:"), ("xref:", "design.adoc"))

    def test_from_a_capability_to_another_capabilitys_design(self):
        self.assertEqual(
            rewrite("openspec/specs/tables/design.adoc", "../roll-physics/design.adoc#coordinates", "xref:"),
            ("xref:", "roll-physics.adoc#coordinates"),
        )

    def test_the_prototype_stays_relative(self):
        self.assertEqual(rewrite("openspec/specs/tables/design.adoc", "../../../design/dInfinity.dc.html"),
                         ("link:", "../design/dInfinity.dc.html"))

    def test_a_source_file_goes_to_github_at_the_ref(self):
        self.assertEqual(rewrite("README.adoc", "LICENSE", ref="v1.2.3"), ("link:", f"{BLOB}/v1.2.3/LICENSE"))

    def test_a_folder_goes_to_githubs_tree(self):
        self.assertEqual(rewrite("README.adoc", "examples/"), ("link:", f"{TREE}/main/examples"))

    def test_the_design_folder_is_a_folder_not_the_prototype(self):
        self.assertEqual(rewrite("openspec/specs/tables/design.adoc", "../../../design/"), ("link:", f"{TREE}/main/design"))

    def test_markdown_the_site_cannot_render_goes_to_github(self):
        self.assertEqual(rewrite("README.adoc", "SECURITY.md"), ("link:", f"{BLOB}/main/SECURITY.md"))

    def test_an_image_in_assets_is_published_with_the_site(self):
        self.assertEqual(rewrite("README.adoc", "docs/assets/logo-light.svg", "image::"),
                         ("image::", "assets/logo-light.svg"))

    def test_an_image_elsewhere_is_shown_from_github(self):
        self.assertEqual(rewrite("sample-sets/README.adoc", "marble/textures/cube.png", "image:"),
                         ("image:", f"{BLOB}/main/sample-sets/marble/textures/cube.png?raw=true"))

    def test_external_targets_are_left_alone(self):
        for target in ("https://example.org/x", "mailto:a@b", "#anchor", "{url-thing}"):
            self.assertEqual(rewrite("README.adoc", target), ("link:", target))

    def test_a_missing_target_is_refused(self):
        with self.assertRaises(assemble.BrokenLink):
            rewrite("docs/a.adoc", "nope.adoc", "xref:")

    def test_a_document_without_a_page_is_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "docs").mkdir()
            (root / "docs" / "new.adoc").write_text("= New\n")
            with self.assertRaises(assemble.BrokenLink):
                assemble.rewrite_target("README.adoc", "xref:", "docs/new.adoc", "main", root)


class RewritePageTest(unittest.TestCase):
    def test_links_are_rewritten_in_place(self):
        text = "See xref:openspec/specs/tables/design.adoc#textures[Tables] and link:LICENSE[the licence].\n"
        self.assertEqual(assemble.rewrite_page("README.adoc", text, "main", ROOT),
                         f"See xref:tables.adoc#textures[Tables] and link:{BLOB}/main/LICENSE[the licence].\n")

    def test_a_badge_link_is_rewritten_like_any_other(self):
        text = "image:https://img.shields.io/x.svg[Licence,link=LICENSE] image:https://img.shields.io/b.svg[B,link=#platform]\n"
        self.assertEqual(assemble.rewrite_page("README.adoc", text, "main", ROOT),
                         f"image:https://img.shields.io/x.svg[Licence,link={BLOB}/main/LICENSE] "
                         "image:https://img.shields.io/b.svg[B,link=#platform]\n")

    def test_a_badge_linking_a_document_links_its_page(self):
        text = "image:https://img.shields.io/x.svg[Status,link=docs/STATUS.adoc]\n"
        self.assertEqual(assemble.rewrite_page("README.adoc", text, "main", ROOT),
                         "image:https://img.shields.io/x.svg[Status,link=STATUS.html]\n")

    def test_mermaid_is_handed_to_kroki(self):
        text = "[source,mermaid]\n----\ngraph TD\n----\n"
        self.assertEqual(assemble.rewrite_page("docs/a.adoc", text, "main", ROOT),
                         "[mermaid]\n----\ngraph TD\n----\n")

    def test_the_logo_html_points_at_the_published_images(self):
        text = '<source srcset="docs/assets/logo-dark.svg"><img src="docs/assets/logo-light.svg">'
        self.assertEqual(assemble.rewrite_page("README.adoc", text, "main", ROOT),
                         '<source srcset="_images/assets/logo-dark.svg"><img src="_images/assets/logo-light.svg">')


class SpecPageTest(unittest.TestCase):
    def test_the_requirements_link_back_to_their_design(self):
        page = assemble.rewrite_page(
            "openspec/specs/tables/spec.md", "Detail: link:design.adoc[design.adoc].\n", "main", ROOT)
        self.assertEqual(page, "Detail: xref:tables.adoc[design.adoc].\n")


class NavAndTitleTest(unittest.TestCase):
    def test_title_of_a_document(self):
        self.assertEqual(assemble.title_of("= Tables\n:idprefix:\n"), "Tables")

    def test_title_of_text_without_one(self):
        self.assertEqual(assemble.title_of("no title\n"), "no title")

    def test_nav_lists_every_page_but_the_start_page_and_the_prototype(self):
        nav = assemble.nav(["index.adoc", "tables.adoc"], {"index.adoc": "dInfinity", "tables.adoc": "Tables"})
        self.assertIn("* xref:tables.adoc[Tables]", nav)
        self.assertNotIn("index.adoc", nav)
        self.assertIn("../design/dInfinity.dc.html", nav)

    def test_nav_lists_each_capability_with_its_requirements_under_it(self):
        nav = assemble.nav(
            ["index.adoc", "tables.adoc", "tables-requirements.adoc", "accessibility-requirements.adoc"],
            {"index.adoc": "dInfinity"},
            [("tables", "Tables", True), ("accessibility", "Accessibility", False)],
        )
        self.assertIn(".Specification\n* xref:tables.adoc[Tables]\n** xref:tables-requirements.adoc[Requirements]\n"
                      "* xref:accessibility-requirements.adoc[Accessibility]\n", nav)
        self.assertEqual(nav.count("tables.adoc[Tables]"), 1)


class AssembleTest(unittest.TestCase):
    def test_the_component_holds_every_page_the_nav_and_the_images(self):
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "antora"
            pages = assemble.assemble(ROOT, out, "main")
            module = out / "modules" / "ROOT"
            expected = set(assemble.PAGES.values())
            for capability in assemble.capabilities(ROOT):
                if (ROOT / "openspec" / "specs" / capability / "design.adoc").is_file():
                    expected.add(f"{capability}.adoc")
                if (ROOT / "openspec" / "specs" / capability / "spec.md").is_file():
                    expected.add(f"{capability}-requirements.adoc")
            self.assertEqual(set(pages), expected)
            for page in pages:
                self.assertTrue((module / "pages" / page).is_file(), page)
            self.assertIn("name: dinfinity", (out / "antora.yml").read_text())
            self.assertTrue((module / "nav.adoc").is_file())
            self.assertTrue((module / "images" / "assets" / "logo-light.svg").is_file())
            self.assertFalse((module / "images" / "assets" / "README.adoc").exists())

    def test_main_builds_into_build_antora_under_the_root(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for source in assemble.PAGES:
                (root / source).parent.mkdir(parents=True, exist_ok=True)
                (root / source).write_text("= Page\n")
            (root / "docs" / "assets" / "logo.svg").write_text("<svg/>")
            with redirect_stdout(io.StringIO()) as said:
                self.assertEqual(assemble.main(["assemble.py", "v1.0.0"], root), 0)
            self.assertIn("linking sources at v1.0.0", said.getvalue())
            self.assertTrue((root / "build" / "antora" / "modules" / "ROOT" / "pages" / "index.adoc").is_file())

    def test_main_takes_at_most_a_ref(self):
        with redirect_stderr(io.StringIO()):
            self.assertEqual(assemble.main(["assemble.py", "main", "extra"]), 2)

    def test_main_refuses_what_is_not_a_git_ref(self):
        for ref in ("../../etc", "-rf", "a b", "main..x"):
            with redirect_stderr(io.StringIO()):
                self.assertEqual(assemble.main(["assemble.py", ref]), 2, ref)

    def test_main_refuses_a_document_with_no_page(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "docs").mkdir()
            (root / "docs" / "new.adoc").write_text("= New\n")
            with redirect_stderr(io.StringIO()) as said:
                self.assertEqual(assemble.main(["assemble.py"], root), 1)
            self.assertIn("docs/new.adoc", said.getvalue())

    def test_main_refuses_a_stray_document_in_a_capability(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "openspec" / "specs" / "tables").mkdir(parents=True)
            (root / "openspec" / "specs" / "tables" / "notes.adoc").write_text("= Notes\n")
            with redirect_stderr(io.StringIO()) as said:
                self.assertEqual(assemble.main(["assemble.py"], root), 1)
            self.assertIn("openspec/specs/tables/notes.adoc", said.getvalue())

    def test_main_publishes_a_capability(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for source in assemble.PAGES:
                (root / source).parent.mkdir(parents=True, exist_ok=True)
                (root / source).write_text("= Page\n")
            (root / "docs" / "assets" / "logo.svg").write_text("<svg/>")
            spec = root / "openspec" / "specs" / "tables"
            spec.mkdir(parents=True)
            (spec / "design.adoc").write_text("= Tables\n\n== Geometry\n\nSee link:spec.md[the requirements].\n")
            (spec / "spec.md").write_text("# tables Specification\n\n## Purpose\n\nDetail: [design](design.adoc).\n")
            with redirect_stdout(io.StringIO()):
                self.assertEqual(assemble.main(["assemble.py"], root), 0)
            pages = root / "build" / "antora" / "modules" / "ROOT" / "pages"
            self.assertIn("xref:tables-requirements.adoc[the requirements]", (pages / "tables.adoc").read_text())
            requirements = (pages / "tables-requirements.adoc").read_text()
            self.assertTrue(requirements.startswith("= Tables: requirements\n"))
            self.assertIn("xref:tables.adoc[design]", requirements)

    def test_main_refuses_a_broken_link(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "repo"
            for source in assemble.PAGES:
                (root / source).parent.mkdir(parents=True, exist_ok=True)
                (root / source).write_text("= Page\n")
            (root / "docs" / "assets" / "logo.svg").write_text("<svg/>")
            (root / "docs" / "build-setup.adoc").write_text("= Build\n\nxref:gone.adoc[Gone]\n")
            with redirect_stderr(io.StringIO()) as said:
                self.assertEqual(assemble.main(["assemble.py"], root), 1)
            self.assertIn("gone.adoc", said.getvalue())


if __name__ == "__main__":
    unittest.main()
