import importlib.util, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location("validator",ROOT/"scripts/validate_runtime_modules.py")
validator=importlib.util.module_from_spec(spec); spec.loader.exec_module(validator)
class ValidatorTests(unittest.TestCase):
    def test_sample_valid(self): validator.validate(ROOT/"runtime-modules/systemui-tuner")
    def test_rejects_executable_payload(self):
        for name in ("run.sh","payload.js","library.so"):
            with self.subTest(name=name), tempfile.TemporaryDirectory() as t:
                p=Path(t); (p/"module.json").write_text((ROOT/"runtime-modules/systemui-tuner/module.json").read_text()); (p/name).write_text("not inert")
                with self.assertRaisesRegex(ValueError,"unsupported file"): validator.validate(p)
    def test_rejects_symlink(self):
        with tempfile.TemporaryDirectory() as t:
            p=Path(t); (p/"module.json").write_text((ROOT/"runtime-modules/systemui-tuner/module.json").read_text())
            target=p/"data.txt"; target.write_text("x"); (p/"link.txt").symlink_to(target)
            with self.assertRaisesRegex(ValueError,"symlinks"): validator.validate(p)
if __name__=="__main__": unittest.main()
