#!/usr/bin/env sh
# Tests scripts/release-plan.sh and cliff.toml against histories written in throwaway repositories.
#
#   scripts/release-plan-test.sh
#   PLAN_SHELL=dash scripts/release-plan-test.sh    run the script under another shell
set -eu

script_dir=$(cd "$(dirname "$0")" && pwd)
script="$script_dir/release-plan.sh"
plan_shell=${PLAN_SHELL:-sh}

first_version_notes='The first version of Plantaludum for Android.'

nl='
'

workspace=$(mktemp -d)
trap 'rm -rf "$workspace"' EXIT
trap 'exit 1' HUP INT TERM

# A git hook exports these variables. They would redirect the commands below to the real repository.
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_PREFIX
export GIT_CONFIG_NOSYSTEM=1 GIT_CONFIG_GLOBAL=/dev/null
export GIT_AUTHOR_NAME=test GIT_AUTHOR_EMAIL=test@example.org
export GIT_COMMITTER_NAME=test GIT_COMMITTER_EMAIL=test@example.org

total=0
failures=0
status=0
output=''
repositories=0
head=''

# Starts an empty repository for one case, so that the tags of a case never reach another one.
new_repository() {
  repositories=$((repositories + 1))
  git init -q "$workspace/repository-$repositories"
  cd "$workspace/repository-$repositories"
  tree=$(git write-tree)
  head=''
  plan="$workspace/plan-$repositories"
}

# Adds one commit per message on top of `head`, and moves the branch there: git-cliff refuses a
# repository whose HEAD names a branch without a commit.
commits() {
  for message in "$@"; do
    if [ -z "$head" ]; then
      head=$(printf '%s' "$message" | git commit-tree "$tree")
    else
      head=$(printf '%s' "$message" | git commit-tree "$tree" -p "$head")
    fi
  done
  git update-ref HEAD "$head"
}

# Starts a repository whose last version is 0.3.1, then adds one commit per message.
after_0_3_1() {
  new_repository
  commits 'feat: play a quiz' 'fix(game): keep the score'
  git tag v0.3.1 "$head"
  commits "$@"
}

run_plan() {
  status=0
  output=$("$plan_shell" "$script" "$@" "$plan" 2>&1) || status=$?
}

fail() {
  printf 'FAIL  %s\n      %s\n' "$case_name" "$1"
  case_failed=1
}

begin() {
  case_name=$1
  case_failed=0
  total=$((total + 1))
}

end() {
  if [ "$case_failed" -eq 1 ]; then
    failures=$((failures + 1))
    printf '%s\n' "$output" | sed 's/^/      | /'
  fi
}

assert_status() {
  [ "$status" -eq "$1" ] || fail "exit code $status, expected $1"
}

assert_output() {
  case $output in
    *"$1"*) ;;
    *) fail "the report does not hold: $1" ;;
  esac
}

# assert_file <name> <expected content>
assert_file() {
  if [ -f "$plan/$1" ]; then
    content=$(cat "$plan/$1")
    [ "$content" = "$2" ] || fail "$1 holds '$content', expected '$2'"
  else
    fail "$1 is not written"
  fi
}

assert_notes_hold() {
  case $(cat "$plan/notes.md" 2>/dev/null) in
    *"$1"*) ;;
    *) fail "the notes do not hold: $1" ;;
  esac
}

refute_notes_hold() {
  case $(cat "$plan/notes.md" 2>/dev/null) in
    *"$1"*) fail "the notes must not hold: $1" ;;
  esac
}

assert_no_plan() {
  [ ! -e "$plan" ] || fail 'a plan is written'
}

# publishes <name> <version> <message>...: the version after 0.3.1 and these commits.
publishes() {
  begin "$1"
  expected=$2
  shift 2
  after_0_3_1 "$@"
  run_plan "$head"
  assert_status 0
  assert_file version "$expected"
  end
}

# nothing_to_publish <name> <message>...
nothing_to_publish() {
  begin "$1"
  shift
  after_0_3_1 "$@"
  run_plan "$head"
  assert_status 1
  assert_output 'Nothing to publish'
  assert_no_plan
  end
}

# cannot_run <name> <reason> <argument>...
cannot_run() {
  begin "cannot run: $1"
  reason=$2
  shift 2
  run_plan "$@"
  assert_status 2
  assert_output "release-plan: "
  assert_output "$reason"
  assert_no_plan
  end
}

# The first version

begin 'the first version is 0.1.0, with notes that list no commit'
new_repository
commits 'feat(quiz): rename a quiz' 'fix(profile): keep the avatar after a rotation' 'feat(auth)!: drop the legacy session store'
run_plan "$head"
assert_status 0
assert_file version 0.1.0
assert_file version-code 3
assert_file notes.md "$first_version_notes"
end

begin 'the first version is 0.1.0 when the history holds maintenance commits only'
new_repository
commits 'chore: start the project' 'docs: describe the project'
run_plan "$head"
assert_status 0
assert_file version 0.1.0
assert_file notes.md "$first_version_notes"
end

begin 'the first version ignores a tag that is not a version'
new_repository
commits 'feat: play a quiz'
git tag sdk-v1.2.0 "$head"
git tag v1.2 "$head"
git tag v1.2.0-rc1 "$head"
commits 'fix: keep the score'
run_plan "$head"
assert_status 0
assert_file version 0.1.0
end

# The version number

publishes 'a feature raises the minor number and resets the patch number' 0.4.0 \
  'feat(quiz): rename a quiz' 'fix(profile): keep the avatar after a rotation'
publishes 'fixes only raise the patch number' 0.3.2 \
  'fix(profile): keep the avatar after a rotation' 'fix(game): count a skipped question'
publishes 'a performance improvement raises the patch number' 0.3.2 'perf(feed): load the photos once'
publishes 'a revert raises the patch number' 0.3.2 'revert: rename a quiz'
publishes 'the highest raise applies, whatever the order' 0.4.0 \
  'fix: keep the score' 'feat: rename a quiz' 'chore: update the dependencies' 'fix: keep the avatar'
publishes 'a breaking feature in a 0.x version raises the minor number' 0.4.0 \
  'feat(auth)!: drop the legacy session store'
publishes 'a breaking fix in a 0.x version raises the minor number' 0.4.0 \
  'fix(cache)!: drop the cached games'
publishes 'a breaking change named in the body raises the minor number' 0.4.0 \
  "fix(cache): read the new format${nl}${nl}BREAKING CHANGE: the cached games are dropped"
publishes 'a breaking change of a maintenance type raises the minor number' 0.4.0 \
  'refactor(database)!: drop the cached games'
publishes 'a maintenance commit does not change the raise of a fix' 0.3.2 \
  'docs: describe the releases' 'fix: keep the score' 'ci: build the release variant'
publishes 'a type named in a description raises nothing by itself' 0.3.2 \
  'fix(docs): feat is spelled in full'

begin 'the last version is the highest one, compared number by number'
new_repository
commits 'feat: play a quiz'
git tag v0.9.0 "$head"
commits 'feat: rename a quiz'
git tag v0.10.0 "$head"
commits 'fix: keep the score'
run_plan "$head"
assert_status 0
assert_file version 0.10.1
end

begin 'a version that the commit does not hold is ignored'
new_repository
commits 'feat: play a quiz'
side=$(printf 'feat: an abandoned branch' | git commit-tree "$tree" -p "$head")
git tag v0.5.0 "$side"
commits 'fix: keep the score'
git tag v0.3.1 "$head"
commits 'fix: keep the avatar'
run_plan "$head"
assert_status 0
assert_file version 0.3.2
end

begin 'the plan of an older commit ignores the later ones'
after_0_3_1 'fix: keep the score'
older=$head
commits 'feat: rename a quiz'
run_plan "$older"
assert_status 0
assert_file version 0.3.2
assert_file version-code 3
end

begin 'the same history gives the same number and the same notes twice'
after_0_3_1 'feat(quiz): rename a quiz' 'fix(profile): keep the avatar after a rotation'
run_plan "$head"
assert_status 0
first_version=$(cat "$plan/version" 2>/dev/null) || fail 'version is not written'
first_code=$(cat "$plan/version-code" 2>/dev/null) || fail 'version-code is not written'
first_notes=$(cat "$plan/notes.md" 2>/dev/null) || fail 'notes.md is not written'
rm -rf "$plan"
run_plan "$head"
assert_status 0
assert_file version "$first_version"
assert_file version-code "$first_code"
assert_file notes.md "$first_notes"
end

# Nothing to publish

nothing_to_publish 'no commit since the last version'
nothing_to_publish 'maintenance commits only' \
  'docs: describe the releases' 'chore: update the dependencies' 'ci: build the release variant' \
  'test: cover the score' 'build: raise the compile SDK' 'style: format the sources' \
  'refactor(game): split the view model'

# The notes

begin 'the notes list the features and the fixes, and leave out a maintenance commit'
after_0_3_1 'feat(quiz): rename a quiz' 'fix(profile): keep the avatar after a rotation' \
  'chore: update the dependencies'
run_plan "$head"
assert_status 0
assert_file notes.md "## Features

- **quiz**: rename a quiz

## Fixes

- **profile**: keep the avatar after a rotation"
refute_notes_hold 'update the dependencies'
end

begin 'the notes have one heading per group, in a fixed order'
after_0_3_1 'revert: rename a quiz' 'perf(feed): load the photos once' 'fix: keep the score' \
  'feat: sort the quizzes' 'feat(quiz): rename a quiz'
run_plan "$head"
assert_status 0
assert_file notes.md "## Features

- sort the quizzes
- **quiz**: rename a quiz

## Fixes

- keep the score

## Performance

- **feed**: load the photos once

## Reverted

- rename a quiz"
end

begin 'the notes mark a breaking change'
after_0_3_1 'feat(auth)!: drop the legacy session store' 'fix: keep the score' \
  'refactor(database)!: drop the cached games'
run_plan "$head"
assert_status 0
assert_notes_hold '- **Breaking** **auth**: drop the legacy session store'
assert_notes_hold '- keep the score'
assert_notes_hold "## Other changes${nl}${nl}- **Breaking** **database**: drop the cached games"
end

begin 'the notes hold no hash, no author and no body'
after_0_3_1 "feat(quiz): rename a quiz${nl}${nl}The owner renames it from its page.${nl}${nl}Refs: PLANT-1"
run_plan "$head"
assert_status 0
assert_file notes.md "## Features

- **quiz**: rename a quiz"
refute_notes_hold "$(git rev-parse --short "$head")"
refute_notes_hold 'test@example.org'
end

# The version code

begin 'the version code is the number of commits, and rises with each commit'
after_0_3_1 'fix: keep the score'
run_plan "$head"
assert_status 0
assert_file version-code 3
commits 'docs: describe the releases' 'fix: keep the avatar'
rm -rf "$plan"
run_plan "$head"
assert_status 0
assert_file version-code 5
end

begin 'cannot run: a version code that is not higher than the one of a published version'
new_repository
commits 'feat: play a quiz'
base=$head
commits 'fix: keep the score' 'fix: keep the avatar'
git tag v0.3.1 "$head"
head=$base
commits 'feat: a rewritten history'
run_plan "$head"
assert_status 2
assert_output 'the version code 2 is not higher than 3, the one of the version 0.3.1'
assert_no_plan
end

# What stops the plan

after_0_3_1 'fix: keep the score'
cannot_run 'an unknown commit' "cannot resolve 'no-such-commit'" no-such-commit

git clone -q --depth 1 "file://$workspace/repository-$repositories" "$workspace/shallow" 2>/dev/null ||
  git -c protocol.file.allow=always clone -q --depth 1 "file://$workspace/repository-$repositories" "$workspace/shallow"
cd "$workspace/shallow"
plan="$workspace/plan-shallow"
cannot_run 'a shallow clone' 'the clone is shallow' HEAD

cd "$workspace/repository-$repositories"
plan="$workspace/plan-other-git-cliff"
mkdir "$workspace/bin"
printf '#!/bin/sh\necho "git-cliff 0.0.1"\n' >"$workspace/bin/git-cliff"
chmod +x "$workspace/bin/git-cliff"
real_path=$PATH
PATH="$workspace/bin:$PATH"
cannot_run 'another version of git-cliff' 'git-cliff is at the version 0.0.1' "$head"
PATH=$real_path

mkdir "$workspace/plain"
cd "$workspace/plain"
plan="$workspace/plan-plain"
GIT_CEILING_DIRECTORIES=$workspace
export GIT_CEILING_DIRECTORIES
cannot_run 'a folder outside a repository' 'not in a git repository' HEAD

if [ "$failures" -gt 0 ]; then
  printf '\n%s of %s cases failed\n' "$failures" "$total"
  exit 1
fi
printf '%s cases passed\n' "$total"
