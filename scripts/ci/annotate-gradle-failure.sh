#!/usr/bin/env bash
# Turns the reason a Gradle build failed into GitHub annotations, so the failure can be read
# from the run's annotations (and the checks API) without opening the full log.
# Usage: annotate-gradle-failure.sh LOG [TITLE]
# Never fails the step itself: the caller exits non-zero after it.
set -uo pipefail
log="${1:?usage: annotate-gradle-failure.sh LOG [TITLE]}"
title="${2:-Gradle 失败}"
if [ ! -f "$log" ]; then
  echo "::error title=${title}::没有找到 Gradle 日志：$log"
  exit 0
fi
# The first compiler and Gradle error lines, joined into one annotation.
first=$(grep -E '^e: |error:|Execution failed|FAILURE:|What went wrong|Could not |Caused by:|> Task .* FAILED|^\* Try:' "$log" \
  | head -n 30 | cut -c1-240 | tr '\n' '|')
echo "::error title=${title}::${first:-日志里没有认得的错误行}"
# The tail of the log, in case the lines above are only the symptom.
tail -n 30 "$log" | tr '\n' '|' | cut -c1-1500 | sed "s/^/::error title=${title}（日志末尾）::/"
exit 0
