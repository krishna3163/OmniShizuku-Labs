import importlib.util, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location("validator",ROOT/"scripts/validate_runtime_modules.py")
validator=importlib.util.module_from_spec(spec); spec.loader.exec_module(validator)
class ValidatorTests(unittest.TestCase):
    def test_sample_valid(self): validator.validate(ROOT/"runtime-modules/systemui-tuner")
    def test_rejects_shell_payload(self):
        with tempfile.TemporaryDirectory() as t:
            p=Path(t); (p/"module.json").write_text((ROOT/"runtime-modules/systemui-tuner/module.json").read_text()); (p/"run.sh").write_text("echo bad")
            with self.assertRaisesRegex(ValueError,"executable payload"): validator.validate(p)
    def test_rejects_symlink(self):
        with tempfile.TemporaryDirectory() as t:
            p=Path(t); (p/"module.json").write_text((ROOT/"runtime-modules/systemui-tuner/module.json").read_text())
            target=p/"data.txt"; target.write_text("x"); (p/"link.txt").symlink_to(target)
            with self.assertRaisesRegex(ValueError,"symlinks"): validator.validate(p)
if __name__=="__main__": unittest.main()
