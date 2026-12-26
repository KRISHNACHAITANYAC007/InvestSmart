"""Mocked configuration safety checks. No provider, model or financial database."""
import copy
import importlib.util
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

spec = importlib.util.spec_from_file_location("boundary", Path(__file__).with_name("verify-research-boundary.py"))
boundary = importlib.util.module_from_spec(spec); spec.loader.exec_module(boundary)


def fixture():
    return {"HostConfig":{"NetworkMode":"none","ReadonlyRootfs":True,"Privileged":False,"AutoRemove":False,
        "CapDrop":["ALL"],"SecurityOpt":["no-new-privileges"],"Memory":134217728,"NanoCpus":1000000000,
        "PidsLimit":32,"LogConfig":{"Type":"none"},"IpcMode":"private"},
        "Config":{"User":"65534:65534","Image":"synthetic-image","Entrypoint":["java"],
            "Cmd":["--limit-modules","java.base","-cp","/boundary/boundary.jar",boundary.MAIN],
            "Labels":{"investsmart.scope":"research-boundary-v1"},"Env":["PATH=/synthetic"]},
        "Mounts":[{"Destination":"/boundary/boundary.jar","Source":"jar","Type":"bind","RW":False},
                  {"Destination":"/input","Source":"input","Type":"bind","RW":False}]}


class ResearchBoundaryTests(unittest.TestCase):
    def verify(self, info): boundary.inspect_boundary(info, "jar", "input", "synthetic-image")
    def test_approved_configuration(self): self.verify(fixture())
    def test_owner_and_jvm_environment_are_not_inherited(self):
        result=boundary.environment({"PATH":"os","DB_PASSWORD":"canary","UPSTOX_API_TOKEN":"canary",
            "KITE_ACCESS_TOKEN":"canary","JAVA_TOOL_OPTIONS":"override","CLASSPATH":"application",
            "DOCKER_HOST":"remote","DOCKER_CONTEXT":"remote","SPRING_PROFILES_ACTIVE":"local"})
        expected={"PATH":"os"}
        if boundary.os.name=="nt": expected["DOCKER_CONTEXT"]="desktop-linux"
        self.assertEqual(expected,result)
    def test_network_or_host_process_namespace_rejected(self):
        for key,value in [("NetworkMode","bridge"),("PidMode","host"),("IpcMode","host"),("PortBindings",{"8080":[]})]:
            info=fixture();info["HostConfig"][key]=value
            with self.subTest(key=key),self.assertRaises(RuntimeError):self.verify(info)
    def test_privilege_writes_and_automatic_volume_deletion_rejected(self):
        for key,value in [("ReadonlyRootfs",False),("Privileged",True),("AutoRemove",True),("CapDrop",[]),("SecurityOpt",[]),("PidsLimit",0)]:
            info=fixture();info["HostConfig"][key]=value
            with self.subTest(key=key),self.assertRaises(RuntimeError):self.verify(info)
    def test_extra_or_writable_owner_mount_rejected(self):
        for modification in [lambda x:x["Mounts"].append({"Destination":"/owner","Source":"owner","Type":"bind","RW":False}),
                lambda x:x["Mounts"][0].update(RW=True),lambda x:x["Mounts"][0].update(Source="owner")]:
            info=fixture();modification(info)
            with self.assertRaises(RuntimeError):self.verify(info)
    def test_root_or_modified_runtime_command_rejected(self):
        for key,value in [("User","0:0"),("Cmd",["spring"]),("Image","foreign"),("Entrypoint",["sh"])]:
            info=fixture();info["Config"][key]=value
            with self.subTest(key=key),self.assertRaises(RuntimeError):self.verify(info)
    def test_credential_and_jvm_variables_inside_container_rejected(self):
        for name in ["DB_PASSWORD","API_KEY","KITE_ACCESS_TOKEN","JAVA_TOOL_OPTIONS"]:
            info=fixture();info["Config"]["Env"].append(name+"=synthetic-canary")
            with self.subTest(name=name),self.assertRaises(RuntimeError):self.verify(info)
    def test_application_classpath_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            jar=Path(directory)/"fixture.jar"
            with zipfile.ZipFile(jar,"w") as out:out.writestr("com/example/investsmart/trading/Wallet.class",b"synthetic")
            with self.assertRaises(RuntimeError):boundary.verify_jar(jar)
    def test_external_arguments_rejected_before_docker(self):
        with patch.object(boundary,"call") as call:
            with self.assertRaises(RuntimeError):boundary.main(["--provider","synthetic-canary"])
            call.assert_not_called()
    def test_no_start_after_failed_inspection_and_cleanup_preserves_volumes(self):
        import json
        with tempfile.TemporaryDirectory() as directory:
            jar=Path(directory)/"fixture.jar";jar.write_bytes(b"synthetic")
            inputs=Path(directory)/"input";inputs.mkdir()
            info=fixture();info["HostConfig"]["NetworkMode"]="bridge"
            def command(args, **kwargs):
                if args[1]=="inspect":return json.dumps([info]).encode()
                return b""
            with patch.object(boundary,"call",side_effect=command) as calls:
                with self.assertRaises(RuntimeError):boundary.run_container(jar,inputs,"synthetic-image")
                arguments=[x.args[0] for x in calls.call_args_list]
                self.assertFalse(any(x[1]=="start" for x in arguments))
                self.assertTrue(any(x[1:3]==["rm","--force"] for x in arguments))
                self.assertFalse(any("--volumes" in x or "-v" in x or "--rm" in x for x in arguments))


if __name__ == "__main__": unittest.main()
