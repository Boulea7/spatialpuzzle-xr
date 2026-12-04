#!/usr/bin/env bash
# =============================================================================
# check-ip-gate.sh — SpatialPuzzle 干净室 IP / 对标名称门禁（SPEC §1.5、§4 第 19 项）
#
# 扫描范围（任务契约）：app/、store/ 与仓根物料（根目录普通文本文件）。
# docs/ 是调研规格白名单（docs/CLONE_SPEC.md 等会引用对标产品名做功能对比），
# tools/ 内的门禁词表与第三方工具源码也不在产品物料扫描范围。
#
# 词表：对标拼图产品中文名/英文名/厂商名，以及第三方影视/游戏 IP 词。
# 命中任一即退出 1，并只打印 file:line（不输出整行之外的上下文）。
# 二进制图片（PNG/JPG）由 grep -I 跳过；本脚本自身位于 scripts/，不被扫描。
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# 用 | 连接的扩展正则（grep -E -i）。英文词按词边界尽量精确，避免误伤普通单词。
PATTERN='拼图巡游|魔法拼图|梦幻拼图|拼图大冒险|拼图王国|'
PATTERN+='Puzzling[[:space:]]*Places|realities\.io|\bCubism\b|'
PATTERN+='拼图之旅|拼图大师|'
# 第三方影视 / 游戏 / 动漫 IP 与厂商词（产品内容库、代码、商店文案均不得出现）。
PATTERN+='马里奥|马力欧|任天堂|宝可梦|精灵宝可梦|皮卡丘|'
PATTERN+='迪士尼|迪斯尼|漫威|蜘蛛侠|钢铁侠|复仇者联盟|哈利波特|星球大战|'
PATTERN+='塞尔达|超级马里奥|超级马力欧|'
PATTERN+='原神|米哈游|崩坏|王者荣耀|和平精英|蛋仔派对|光遇|第五人格|'
PATTERN+='\bMario\b|\bNintendo\b|\bPokemon\b|\bPok[ée]mon\b|\bPikachu\b|'
PATTERN+='\bDisney\b|\bMarvel\b|Spider-?Man|Iron[[:space:]]?Man|'
PATTERN+='Harry[[:space:]]?Potter|Star[[:space:]]?Wars|\bZelda\b|'
PATTERN+='Genshin|Honkai|Roblox|Fortnite|Among[[:space:]]?Us|Minecraft'

FAIL=0
MATCHES=""

# 1) app/ 与 store/ 全树（排除构建产物；-I 跳过二进制）。
while IFS= read -r -d '' f; do
  if grep -InE -i -- "$PATTERN" "$f" 2>/dev/null; then
    FAIL=1
  fi
done < <(find app store -type f \
  -not -path '*/build/*' \
  -not -name '*.png' -not -name '*.jpg' -not -name '*.jpeg' \
  -not -name '*.webp' -not -name '*.ogg' -not -name '*.wav' \
  -print0 2>/dev/null)

# 2) 仓根物料（普通文件；不含目录、不含 .git）。
while IFS= read -r -d '' f; do
  if grep -InE -i -- "$PATTERN" "$f" 2>/dev/null; then
    FAIL=1
  fi
done < <(find . -maxdepth 1 -type f -print0)

if [[ "$FAIL" -ne 0 ]]; then
  echo "[IP-GATE FAIL] 发现第三方对标产品名或影视/游戏 IP 词；产品代码/资源/商店物料不得包含（docs/ 调研白名单除外）。" >&2
  exit 1
fi

echo "IP gate passed: no competitor/IP terms in app/, store/ or root materials."
