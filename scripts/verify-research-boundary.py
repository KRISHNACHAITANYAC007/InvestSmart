"""Build/test a standalone Java-base-only foundation and probe two sealed synthetic runs.
No application bootstrap, trading code, provider, model or user-selected input is executed.
"""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import uuid
import zipfile

ROOT = Path(__file__).resolve().parent.parent
PACKAGE = "com/example/investsmart/researchboundary"
MAIN = "com.example.investsmart.researchboundary.BoundaryMain"
LABEL = "investsmart.scope=research-boundary-v1"
APPROVED_RUNTIME_IMAGE = "sha256:18bb4a91a3dea3f03ee31d3755af34dfb40f904fc77ab56cdc2f092e32fff9c2"
OS_KEYS = set("PATH PATHEXT SYSTEMROOT WINDIR COMSPEC TEMP TMP USERPROFILE HOME HOMEDRIVE HOMEPATH APPDATA LOCALAPPDATA PROGRAMDATA PROGRAMFILES JAVA_HOME LANG LC_ALL".split())


def environment(source):
    result = {key: value for key, value in source.items() if key.upper() in OS_KEYS}
    if os.name == "nt": result["DOCKER_CONTEXT"] = "desktop-linux"
    return result


def call(args, timeout=90):
    result = subprocess.run(args, cwd=ROOT, env=environment(os.environ), stdout=subprocess.PIPE,
                            stderr=subprocess.PIPE, timeout=timeout, check=False)
    if result.returncode: raise RuntimeError("BOUNDARY_STEP_FAILED")
    if len(result.stdout) > 1_000_000: raise RuntimeError("BOUNDARY_OUTPUT_REJECTED")
    return result.stdout


def canonical(path):
    text = str(path).replace("\\", "/").lower()
    if text.startswith("/run/desktop/mnt/host/"):
        text = text[len("/run/desktop/mnt/host/"):]
        text = text[0] + ":" + text[1:]
    return text


def inspect_boundary(info, jar, inputs, image):
    host, config = info["HostConfig"], info["Config"]
    if not (host["NetworkMode"] == "none" and host["ReadonlyRootfs"] and not host["Privileged"]
            and not host.get("AutoRemove") and config["User"] == "65534:65534"
            and host["CapDrop"] == ["ALL"] and "no-new-privileges" in host["SecurityOpt"]
            and host["Memory"] == 134217728 and host["NanoCpus"] == 1000000000
            and host["PidsLimit"] == 32 and not host.get("PortBindings")
            and not host.get("Binds") and not host.get("Devices") and not host.get("DeviceRequests")
            and host.get("PidMode", "") == "" and host.get("IpcMode") == "private"
            and host["LogConfig"]["Type"] == "none" and config["Image"] == image
            and config["Entrypoint"] == ["java"]
            and config["Cmd"] == ["--limit-modules", "java.base", "-cp", "/boundary/boundary.jar", MAIN]
            and config["Labels"].get("investsmart.scope") == "research-boundary-v1"):
        raise RuntimeError("UNSAFE_BOUNDARY_CONFIGURATION")
    for entry in config.get("Env", []):
        name = entry.split("=", 1)[0]
        if re.search(r"TOKEN|PASSWORD|SECRET|CREDENTIAL|DB_URL|UPSTOX|KITE|SPRING|API_KEY|JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS|_JAVA_OPTIONS", name, re.I):
            raise RuntimeError("UNSAFE_BOUNDARY_ENVIRONMENT")
    mounts = info["Mounts"]
    expected = {"/boundary/boundary.jar": canonical(jar), "/input": canonical(inputs)}
    if len(mounts) != 2 or {m["Destination"] for m in mounts} != set(expected):
        raise RuntimeError("UNSAFE_BOUNDARY_MOUNTS")
    for mount in mounts:
        if mount["Type"] != "bind" or mount["RW"] or canonical(mount["Source"]) != expected[mount["Destination"]]:
            raise RuntimeError("UNSAFE_BOUNDARY_MOUNTS")


def verify_jar(jar):
    with zipfile.ZipFile(jar) as archive:
        classes = {n for n in archive.namelist() if n.endswith(".class")}
        if classes != {PACKAGE + "/" + n for n in ["BoundaryContract.class", "BoundaryContract$Validated.class", "BoundaryMain.class"]}:
            raise RuntimeError("UNSAFE_BOUNDARY_CLASSPATH")
        if any(n.endswith(".jar") or ".." in n.split("/") for n in archive.namelist()):
            raise RuntimeError("UNSAFE_BOUNDARY_CLASSPATH")


def generate_inputs(directory):
    directory.mkdir()
    data = b"event_time,available_at,value\n" + b"".join(
        f"2026-01-01T00:0{i}:00Z,2026-01-01T00:0{i}:01Z,{7+i}.00\n".encode() for i in range(3))
    sha = hashlib.sha256(data).hexdigest()
    manifest = f"schema=boundary-v1\nsourceKind=SYNTHETIC\nsourceId=generated-fixture-v1\nrights=SYNTHETIC_NO_MARKET_DATA\ngeneratedAt=2026-01-01T00:00:00Z\nasOf=2026-01-01T00:03:00Z\ninitialVirtualCapital=100000.00\nseed=7\nadjustments=NONE_SYNTHETIC\nuniverse=SYNTHETIC_FIXED\nsha256={sha}\n"
    (directory / "data.csv").write_bytes(data)
    (directory / "manifest.txt").write_bytes(manifest.encode("ascii"))
    return sha


def run_container(jar, inputs, image):
    name = "investsmart-research-boundary-" + uuid.uuid4().hex
    for path in [jar, inputs, *inputs.iterdir()]:
        if path.is_symlink() or (path.is_file() and path.stat().st_nlink != 1): raise RuntimeError("UNSAFE_FIXTURE_PATH")
    created = False
    try:
        call(["docker", "create", "--name", name, "--label", LABEL, "--network", "none", "--read-only",
              "--user", "65534:65534", "--cap-drop", "ALL", "--security-opt", "no-new-privileges",
              "--pids-limit", "32", "--memory", "128m", "--cpus", "1", "--log-driver", "none",
              "--mount", f"type=bind,source={jar},target=/boundary/boundary.jar,readonly",
              "--mount", f"type=bind,source={inputs},target=/input,readonly", "--entrypoint", "java", image,
              "--limit-modules", "java.base", "-cp", "/boundary/boundary.jar", MAIN])
        created = True
        info = json.loads(call(["docker", "inspect", name]))[0]
        inspect_boundary(info, jar, inputs, image)  # verify before any Java execution
        raw = call(["docker", "start", "--attach", name], timeout=20).strip()
        if len(raw) > 4096: raise RuntimeError("UNEXPECTED_RECEIPT")
        after = json.loads(call(["docker", "inspect", name]))[0]
        inspect_boundary(after, jar, inputs, image)
        if after["State"]["ExitCode"] != 0 or after["State"]["Running"]: raise RuntimeError("BOUNDARY_RUN_FAILED")
        result = json.loads(raw)
        if set(result) != {"schema", "source", "datasetSha256", "rows", "initialVirtualCapital", "seed", "executionAuthority", "financialWrites", "modelAccess"}:
            raise RuntimeError("UNEXPECTED_RECEIPT")
        return result
    finally:
        if created:
            owned = json.loads(call(["docker", "inspect", name]))[0]
            if owned["Config"]["Labels"].get("investsmart.scope") != "research-boundary-v1":
                raise RuntimeError("REFUSED_FOREIGN_CLEANUP")
            call(["docker", "rm", "--force", name])  # no --rm, -v, volume deletion or prune


def main(args):
    if args: raise RuntimeError("NO_RESEARCH_ARGUMENTS_SUPPORTED")
    context = call(["docker", "context", "show"]).decode().strip()
    endpoint = json.loads(call(["docker", "context", "inspect", context]))[0]["Endpoints"]["docker"]["Host"]
    if endpoint not in {"npipe:////./pipe/dockerDesktopLinuxEngine", "unix:///var/run/docker.sock"}:
        raise RuntimeError("LOCAL_DOCKER_REQUIRED")
    image_info = json.loads(call(["docker", "image", "inspect", "eclipse-temurin:21-jre"]))[0]
    image = image_info["Id"]
    if image != APPROVED_RUNTIME_IMAGE or image_info["Config"].get("Volumes"):
        raise RuntimeError("LOCAL_VOLUME_FREE_RUNTIME_REQUIRED")
    run = ROOT / "target" / "research-boundary" / uuid.uuid4().hex
    classes = run / "classes"; classes.mkdir(parents=True)
    sources = [ROOT / "research-boundary" / "src" / PACKAGE / n for n in ["BoundaryContract.java", "BoundaryMain.java"]]
    call(["javac", "--release", "21", "--limit-modules", "java.base", "-d", str(classes), *map(str, sources)])
    jar = run / "boundary.jar"
    call(["jar", "--create", "--file", str(jar), "--date=2026-01-01T00:00:00Z", "-C", str(classes), "."])
    verify_jar(jar)
    if call(["jdeps", "--print-module-deps", str(jar)]).decode().strip() != "java.base":
        raise RuntimeError("UNEXPECTED_MODULE_DEPENDENCY")
    test = ROOT / "research-boundary" / "test" / PACKAGE / "BoundaryContractChecks.java"
    call(["javac", "--release", "21", "--limit-modules", "java.base", "-cp", str(classes), "-d", str(classes), str(test)])
    checks = json.loads(call(["java", "--limit-modules", "java.base", "-cp", str(classes), "com.example.investsmart.researchboundary.BoundaryContractChecks"]))
    inputs = run / "input"; sha = generate_inputs(inputs)
    first = run_container(jar, inputs, image); second = run_container(jar, inputs, image)
    if first != second or first != {"schema":"boundary-receipt-v1","source":"SYNTHETIC","datasetSha256":sha,
            "rows":3,"initialVirtualCapital":"100000.00","seed":7,"executionAuthority":"NONE","financialWrites":False,"modelAccess":False}:
        raise RuntimeError("NONREPRODUCIBLE_RECEIPT")
    receipt = {"status":"PASS", "scope":"Generated-only foundation validation/probe; no strategies, backtest, provider or model execution",
        "javaChecks":checks,"sandboxRuns":2,"reproducible":True,"image":image,
        "artifactSha256":hashlib.sha256(jar.read_bytes()).hexdigest(),"receipt":first,
        "sourceSha256":{str(p.relative_to(ROOT)):hashlib.sha256(p.read_bytes()).hexdigest() for p in [*sources, test, Path(__file__), ROOT / "scripts/test_research_boundary.py"]},
        "controls":{"network":"none","readOnly":True,"user":"65534:65534","mounts":"generated jar and synthetic input only","modules":["java.base"],"credentialsPassed":False,"dockerVolumesDeleted":False}}
    (run / "evidence.json").write_text(json.dumps(receipt,indent=2)+"\n",encoding="utf-8")
    print(json.dumps({"status":"PASS","javaChecks":checks["checks"],"sandboxRuns":2,"evidence":str(run / "evidence.json")}))


if __name__ == "__main__":
    try: main(sys.argv[1:])
    except Exception:
        print("RESEARCH_BOUNDARY_VERIFICATION_FAILED; no research feature authorization inferred", file=sys.stderr)
        sys.exit(2)
