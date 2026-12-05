"""Tests for spec_markdown.py. Run with: python3 -m unittest discover -s tools/docs-site"""

import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import spec_markdown  # noqa: E402

SPEC = """# roll-physics Specification

## Purpose

What the physics guarantees. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: The physics result is the roll
The value of a die SHALL be the face that comes to rest on top.

#### Scenario: A die lands
- **WHEN** a d6 comes to rest with 4 up
- **THEN** the roll reads `4`
"""


class InlineTest(unittest.TestCase):
    def test_code_is_passed_through_literally(self):
        self.assertEqual(spec_markdown.inline("type `2d20kh1 + 6`"), "type `+2d20kh1 + 6+`")

    def test_nothing_inside_code_is_read_as_markup(self):
        self.assertEqual(spec_markdown.inline("`**x** [a](b)`"), "`+**x** [a](b)+`")

    def test_double_backticks_hold_a_backtick(self):
        self.assertEqual(spec_markdown.inline("`` a`b ``"), "`+a`b+`")

    def test_bold(self):
        self.assertEqual(spec_markdown.inline("- **WHEN** it rains"), "- *WHEN* it rains")

    def test_italic_with_star_or_underscore(self):
        self.assertEqual(spec_markdown.inline("*one* and _two_"), "_one_ and _two_")

    def test_an_underscore_inside_a_word_is_not_italic(self):
        self.assertEqual(spec_markdown.inline("size_mm and glow_color"), "size_mm and glow_color")

    def test_a_lone_star_is_not_italic(self):
        self.assertEqual(spec_markdown.inline("3 * 4 * 5"), "3 * 4 * 5")

    def test_link(self):
        self.assertEqual(spec_markdown.inline("see [the design](design.adoc#x)"), "see link:design.adoc#x[the design]")

    def test_link_text_with_code_holding_a_bracket(self):
        # Asciidoctor lifts passthroughs out before it reads macros, so the
        # bracket inside the code does not end the link's text.
        self.assertEqual(spec_markdown.inline("[`a]` here](x.md)"), "link:x.md[`+a]+` here]")

    def test_a_bracket_in_the_text_means_it_is_not_a_link(self):
        self.assertEqual(spec_markdown.inline("[a] b](x.md)"), "[a] b](x.md)")

    def test_an_attribute_reference_is_escaped(self):
        self.assertEqual(spec_markdown.inline("roll {skull-d6}"), "roll \\{skull-d6}")

    def test_a_toml_table_name_is_escaped_not_passed_through(self):
        # A passthrough would still be catalogued as an anchor, twice over.
        self.assertEqual(spec_markdown.inline("each `[[die]]` entry"), "each `\\[[die]]` entry")

    def test_code_with_more_than_a_table_name_is_passed_through(self):
        self.assertEqual(spec_markdown.inline("`[[die]] id = 1`"), "`+[[die]] id = 1+`")

    def test_braces_in_code_are_left_alone(self):
        self.assertEqual(spec_markdown.inline("`3{skull-d6}kh1`"), "`+3{skull-d6}kh1+`")


class ConvertTest(unittest.TestCase):
    def setUp(self):
        self.page = spec_markdown.convert(SPEC, "Roll physics: requirements")

    def test_the_page_has_the_given_title_and_the_id_style(self):
        self.assertTrue(self.page.startswith("= Roll physics: requirements\n:idprefix:\n:idseparator: -\n"))

    def test_the_files_own_title_is_dropped(self):
        self.assertNotIn("Specification", self.page)

    def test_headings_keep_their_level(self):
        self.assertIn("\n== Purpose\n", self.page)
        self.assertIn("\n=== Requirement: The physics result is the roll\n", self.page)
        self.assertIn("\n==== Scenario: A die lands\n", self.page)

    def test_scenario_bullets(self):
        self.assertIn("\n* *WHEN* a d6 comes to rest with 4 up\n* *THEN* the roll reads `+4+`\n", self.page)

    def test_the_link_to_the_design(self):
        self.assertIn("link:design.adoc[design.adoc]", self.page)

    def test_ends_with_one_newline(self):
        self.assertTrue(self.page.endswith("`+4+`\n"))

    def test_nested_and_numbered_lists(self):
        page = spec_markdown.convert("# x\n\n- a\n  - b\n1. one\n2. two\n", "X")
        self.assertIn("* a\n** b\n. one\n. two", page)

    def test_a_code_fence(self):
        page = spec_markdown.convert("# x\n\n```toml\n[set]\nid = \"a\"\n```\n", "X")
        self.assertIn('[source,toml]\n----\n[set]\nid = "a"\n----', page)

    def test_a_fence_without_a_language(self):
        page = spec_markdown.convert("# x\n\n```\nplain\n```\n", "X")
        self.assertIn("\n----\nplain\n----", page)
        self.assertNotIn("[source,]", page)

    def test_a_table(self):
        page = spec_markdown.convert("# x\n\n| Die | Faces |\n| --- | --- |\n| d6 | 6 |\n| d20 | 20 |\n", "X")
        self.assertIn('[cols="2*",options="header"]\n|===\n| Die | Faces\n\n| d6\n| 6\n\n| d20\n| 20\n|===', page)

    def test_blank_lines_do_not_pile_up(self):
        self.assertNotIn("\n\n\n", spec_markdown.convert("# x\n\n\n\npara\n\n\n", "X"))


if __name__ == "__main__":
    unittest.main()
