"""Safety regressions use mocked Docker only; no database or owner configuration."""
import importlib.util
import pathlib
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("full_schema", pathlib.Path(__file__).with_name("verify-core-full-schema.py"))
runner = importlib.util.module_from_spec(spec)
spec.loader.exec_module(runner)


class FullSchemaSafetyTests(unittest.TestCase):
    def test_inherited_database_provider_and_jvm_overrides_are_removed(self):
        result = runner.isolated_environment({"Path": "os-path", "JAVA_HOME": "jdk", "DB_URL": "owner",
            "SPRING_DATASOURCE_URL": "owner", "V2_TEST_DB_URL": "owner", "V3_JOURNAL_MYSQL": "true",
            "UPSTOX_API_TOKEN": "private", "JAVA_TOOL_OPTIONS": "override", "MAVEN_ARGS": "override",
            "DOCKER_HOST": "remote", "DOCKER_CONTEXT": "remote"})
        expected = {"Path": "os-path", "JAVA_HOME": "jdk"}
        if runner.os.name == "nt": expected["DOCKER_CONTEXT"] = "desktop-linux"
        self.assertEqual(expected, result)

    def test_missing_container_never_triggers_removal(self):
        with patch.object(runner, "docker", return_value=b"") as docker:
            runner.cleanup()
            self.assertEqual(1, docker.call_count)

    def test_foreign_label_refuses_removal(self):
        with patch.object(runner, "docker", side_effect=[runner.NAME.encode(), b'{"investsmart.scope":"retained"}']) as docker:
            with self.assertRaisesRegex(RuntimeError, "unrecognized"):
                runner.cleanup()
            self.assertEqual(2, docker.call_count)

    def test_only_owned_container_removed_with_volumes_preserved(self):
        with patch.object(runner, "docker", side_effect=[runner.NAME.encode(), b'{"investsmart.scope":"full-schema-synthetic"}', b""]) as docker:
            runner.cleanup()
            self.assertEqual(("rm", "-f", runner.NAME), docker.call_args.args)


if __name__ == "__main__":
    unittest.main()
