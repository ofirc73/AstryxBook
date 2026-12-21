#!/usr/bin/env bash
# One open issue per title: the daily Facebook check's (facebook-canary.yml, tools/canary.ps1)
# and a failed release run's (release-report.sh).
#   canary-issue.sh close <title> <comment>   closes it, when open
#   canary-issue.sh comment <title> <body>    comments on it, or opens it
#   canary-issue.sh edit <title> <body>       rewrites its text, or opens it
# A <comment> or <body> of "-" is read from stdin, at any length: a Windows command line ends at
# 32,767 characters (the daily check's 42,000-character failure list never reached GitHub,
# 2026-12-21), so the daily check sends its text that way (gh reads it from stdin too).
# ISSUE_LABEL, when set, goes on an issue this opens and on an open one it comments on or edits
# (the daily check's callers set it; the release run's issue has none).
# The open issues are listed and matched here, not with --search: search once missed an issue
# opened hours before, so a passing run didn't close it.
set -eu
ACTION=$1 TITLE=$2 TEXT=$3 LABEL=${ISSUE_LABEL:-}
if [ "$TEXT" = - ]; then BODY=(--body-file -); else BODY=(--body "$TEXT"); fi
OPEN=$(gh issue list --state open --limit 200 --json number,title \
  -q ".[] | select(.title == \"$TITLE\") | .number" | head -1)
case $ACTION in
  close) if [ -n "$OPEN" ]; then
      if [ "$TEXT" = - ]; then TEXT=$(cat); fi # short: a passing run's line
      gh issue close "$OPEN" --comment "$TEXT"
    fi ;;
  comment | edit)
    if [ -z "$OPEN" ]; then gh issue create --title "$TITLE" "${BODY[@]}" ${LABEL:+--label "$LABEL"}
    else
      if [ -n "$LABEL" ]; then gh issue edit "$OPEN" --add-label "$LABEL"; fi
      if [ "$ACTION" = comment ]; then gh issue comment "$OPEN" "${BODY[@]}"
      else gh issue edit "$OPEN" "${BODY[@]}"; fi
    fi ;;
  *) echo "usage: $0 close|comment|edit <title> <text>" >&2; exit 2 ;;
esac
