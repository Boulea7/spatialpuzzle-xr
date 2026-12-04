#!/usr/bin/env bash
# =============================================================================
# verify-licenses.sh — 依赖许可证与网络库门禁（SPEC §9、§4 第 19 项）
#
# 1. 运行 `./gradlew :app:dependencies --configuration debugRuntimeClasspath`
#    （离线；依赖元数据已在本机 Gradle 缓存）生成依赖树；
# 2. 从依赖树提取 group:artifact:version 坐标；
# 3. 扫描 Gradle 缓存中对应 POM 的 <licenses>，禁止 GPL/LGPL/AGPL 与
#    CC BY-NC / CC-NC 等非商业许可；
# 4. 依赖树中不得出现网络库坐标（本产品无网络功能，SPEC §8.1 明确不引入）。
#
# 退出 0 = 通过；发现违禁许可 / 网络库 / 依赖解析失败则退出 1。
# 用法：bash scripts/verify-licenses.sh [--offline]
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OFFLINE_FLAG="--offline"
if [[ "${1:-}" == "--online" ]]; then
  OFFLINE_FLAG=""
fi

mkdir -p build/license
DEPS_FILE="build/license/debugRuntimeClasspath.txt"

echo "[license] resolving :app:debugRuntimeClasspath dependency tree..."
# shellcheck disable=SC2086
./gradlew $OFFLINE_FLAG --no-daemon :app:dependencies \
  --configuration debugRuntimeClasspath > "$DEPS_FILE"

python3 -I - "$DEPS_FILE" <<'PY'
import re
import sys
from pathlib import Path

deps_text = Path(sys.argv[1]).read_text(encoding="utf-8", errors="replace")

# 依赖树行形如：
#   +--- androidx.core:core-ktx:1.13.0
#   |    \--- androidx.core:core:1.13.0
#   \--- com.pico.spatial:bom:6.3.4
# 也兼容 "group:artifact:version -> other" 的约束行（取箭头前坐标）。
coord_re = re.compile(r"([A-Za-z0-9_.-]+):([A-Za-z0-9_.-]+):([A-Za-z0-9_.-]+)")
coords: set[tuple[str, str, str]] = set()
for line in deps_text.splitlines():
    if "FAILED" in line or "Could not resolve" in line:
        print(f"[license FAIL] dependency resolution problem in tree: {line.strip()}", file=sys.stderr)
        sys.exit(1)
    head = line.split("->", 1)[0]
    for m in coord_re.finditer(head):
        g, a, v = m.groups()
        # 跳过 Gradle 自身/任务输出里的非坐标噪声（坐标至少含一个点或已知组）。
        coords.add((g, a, v))

# 明确禁止的网络库坐标（SPEC §8.1：不引入 OkHttp/Retrofit/Ktor 等）。
NETWORK_BLOCKLIST = (
    ("com.squareup.okhttp3", "okhttp"),
    ("com.squareup.okhttp3", "okhttp-urlconnection"),
    ("com.squareup.retrofit2", None),
    ("io.ktor", None),
    ("org.apache.httpcomponents", None),
    ("com.google.code.gson", None),  # 本项目 JSON 用 org.json / 自研 codec
)
problems: list[str] = []
for g, a, v in sorted(coords):
    for bg, ba in NETWORK_BLOCKLIST:
        if g == bg and (ba is None or a == ba or a.startswith(ba)):
            problems.append(f"network/forbidden library coordinate: {g}:{a}:{v}")

# 扫描 Gradle 缓存中的 POM 许可。
gradle_home = Path(__import__("os").environ.get("GRADLE_USER_HOME", str(Path.home() / ".gradle")))
cache_root = gradle_home / "caches" / "modules-2" / "files-2.1"

COPYLEFT_PATTERNS = (
    "GNU GENERAL PUBLIC LICENSE", "GPL", "LGPL", "AGPL",
    "CREATIVE COMMONS ATTRIBUTION-NONCOMMERCIAL", "CC BY-NC", "CC-NC",
    "COMMON DEVELOPMENT AND DISTRIBUTION LICENSE",  # CDDL 弱 copyleft，矩阵基线不含
)

pom_checked = 0
for g, a, v in sorted(coords):
    pom_dir = cache_root / g / a / v
    if not pom_dir.is_dir():
        continue
    for pom in pom_dir.rglob("*.pom"):
        pom_checked += 1
        text = pom.read_text(encoding="utf-8", errors="replace").upper()
        # 只看 <licenses> 段，避免依赖描述里的无关字样。
        licenses_block = ""
        lm = re.search(r"<licenses>(.*?)</licenses>", text, re.S)
        if lm:
            licenses_block = lm.group(1)
        for bad in COPYLEFT_PATTERNS:
            if bad in licenses_block:
                problems.append(
                    f"copyleft/non-commercial license '{bad}' in POM {pom} "
                    f"for {g}:{a}:{v}"
                )

print(f"[license] coordinates parsed: {len(coords)}; POMs scanned: {pom_checked}")
if problems:
    for p in problems:
        print(f"[license FAIL] {p}", file=sys.stderr)
    sys.exit(1)
print("[license] passed: no GPL/LGPL/AGPL/CC-NC POM licenses and no network libraries.")
PY
