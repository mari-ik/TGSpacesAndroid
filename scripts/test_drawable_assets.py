import tempfile
import unittest
from pathlib import Path

from drawable_assets import copy_drawable, drawable_file


class DrawableAssetsTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.images = self.root / "res" / "drawable-nodpi"
        self.images.mkdir(parents=True)
        self.source = self.root / "source.webp"
        self.source.write_bytes(b"original artwork")

    def aliases(self, content):
        values = self.root / "res" / "values"
        values.mkdir(exist_ok=True)
        (values / "artwork_aliases.xml").write_text("<resources>" + content + "</resources>")

    def test_ordinary_export_copies_exact_bytes(self):
        target = self.images / "ordinary.webp"
        copy_drawable(self.source, target)
        self.assertEqual(target.read_bytes(), self.source.read_bytes())

    def test_alias_export_uses_canonical_bytes_without_recreating_duplicate(self):
        canonical = self.images / "canonical.webp"
        canonical.write_bytes(self.source.read_bytes())
        self.aliases('<item type="drawable" name="alias">@drawable/canonical</item>')
        target = self.images / "alias.webp"
        copy_drawable(self.source, target)
        self.assertFalse(target.exists())
        self.assertEqual(drawable_file(target), canonical)

    def test_changed_source_cannot_silently_replace_shared_artwork(self):
        canonical = self.images / "canonical.webp"
        canonical.write_bytes(b"different artwork")
        self.aliases('<drawable name="alias">@drawable/canonical</drawable>')
        with self.assertRaises(ValueError):
            copy_drawable(self.source, self.images / "alias.webp")
        self.assertEqual(canonical.read_bytes(), b"different artwork")
        self.assertFalse((self.images / "alias.webp").exists())

    def test_missing_target_and_alias_cycles_are_rejected(self):
        self.aliases('<item type="drawable" name="alias">@drawable/missing</item>')
        with self.assertRaises(ValueError):
            drawable_file(self.images / "alias.webp")
        self.aliases('<item type="drawable" name="alias">@drawable/other</item>'
                     '<item type="drawable" name="other">@drawable/alias</item>')
        with self.assertRaises(ValueError):
            drawable_file(self.images / "alias.webp")


if __name__ == "__main__":
    unittest.main()
