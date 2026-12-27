#!/usr/bin/env sh
# Plans the publication of a commit, as docs/delivery/releases.md describes: the version number,
# the version code and the release notes. It reads the repository and changes nothing in it.
#
#   scripts/release-plan.sh [<commit>] [<output folder>]    default: HEAD, build/release-plan
#
# It writes the files `version`, `version-code` and `notes.md` in the output folder.
#
# Exit codes: 0 the plan is written, 1 there is nothing to publish, 2 the plan could not be made.
set -eu

# The result must not depend on the locale: in the C locale, grep and sort work on bytes.
LC_ALL=C
export LC_ALL

# The notes and the number depend on the behaviour of git-cliff, so another version is refused.
# The release workflow and the `commits` job of ci.yml install this version: change the three together.
git_cliff_version='2.14.2'

first_version='0.1.0'
first_version_notes='The first version of Plantaludum for Android.'
version_tag='^v[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*$'

script_dir=$(cd "$(dirname "$0")" && pwd)
config="$script_dir/../cliff.toml"

cannot_run() {
  printf 'release-plan: %s\n' "$1" >&2
  exit 2
}

# Prints the version tags given on the standard input, the lowest version first.
sorted_by_version() {
  grep -E -e "$version_tag" | sed 's/^v//' | sort -t . -k 1,1n -k 2,2n -k 3,3n | sed 's/^/v/'
}

# The messages of git-cliff matter only when it fails, so they are shown only then.
cliff() {
  cliff_status=0
  cliff_output=$(git-cliff --config "$config" "$@" 2>"$cliff_errors") || cliff_status=$?
  if [ "$cliff_status" -ne 0 ]; then
    cat "$cliff_errors" >&2
    cannot_run "git-cliff failed with the exit code $cliff_status"
  fi
  printf '%s\n' "$cliff_output"
}

commit_argument=${1:-HEAD}
output=${2:-build/release-plan}

[ -f "$config" ] || cannot_run "the configuration $config is missing"
command -v git-cliff >/dev/null 2>&1 ||
  cannot_run "git-cliff is not installed: install the version $git_cliff_version"
installed=$(git-cliff --version | sed 's/^git-cliff //')
[ "$installed" = "$git_cliff_version" ] ||
  cannot_run "git-cliff is at the version $installed: install the version $git_cliff_version"

[ "$(git rev-parse --is-inside-work-tree 2>/dev/null)" = true ] ||
  cannot_run 'the current folder is not in a git repository'
# The version code is a number of commits, and a shallow clone holds only some of them.
[ "$(git rev-parse --is-shallow-repository)" = false ] ||
  cannot_run 'the clone is shallow: fetch the whole history with "git fetch --unshallow"'

commit=$(git rev-parse --verify --quiet --end-of-options "$commit_argument^{commit}") ||
  cannot_run "cannot resolve '$commit_argument' to a commit"

cliff_errors=$(mktemp)
trap 'rm -f "$cliff_errors"' EXIT
trap 'exit 2' HUP INT TERM

last_tag=$(git tag --merged "$commit" | sorted_by_version | tail -n 1)

if [ -z "$last_tag" ]; then
  version=$first_version
  notes=$first_version_notes
else
  if [ "$(git rev-list --count "$last_tag..$commit")" -eq 0 ]; then
    printf 'Nothing to publish: %s is the commit of the version %s.\n' "$commit" "${last_tag#v}"
    exit 1
  fi
  # git-cliff chooses the version it raises among the tags of the repository, not from the range:
  # it could raise an older version, or one that the commit does not hold. Ignoring every other
  # version leaves it the last one only.
  other_tags=$(git tag | sorted_by_version | grep -Fxv -e "$last_tag" | sed 's/\./\\./g' | tr '\n' '|')
  if [ -n "$other_tags" ]; then
    set -- --ignore-tags "^(${other_tags%|})\$" "$last_tag..$commit"
  else
    set -- "$last_tag..$commit"
  fi
  next_tag=$(cliff --bumped-version "$@")
  if [ "$next_tag" = "$last_tag" ]; then
    printf 'Nothing to publish: no commit since the version %s raises the version number.\n' "${last_tag#v}"
    exit 1
  fi
  highest=$(printf '%s\n%s\n' "$last_tag" "$next_tag" | sorted_by_version | tail -n 1)
  [ "$highest" = "$next_tag" ] ||
    cannot_run "git-cliff gave '$next_tag' as the version after ${last_tag#v}"
  version=${next_tag#v}
  notes=$(cliff --strip all "$@")
  [ -n "$notes" ] || cannot_run "the notes of the version $version are empty"
fi

version_code=$(git rev-list --count "$commit")
# The system refuses an update whose version code is not higher than the installed one. The count
# drops below the one of a published version only when the history was rewritten.
for tag in $(git tag | sorted_by_version); do
  published_code=$(git rev-list --count "$tag")
  [ "$version_code" -gt "$published_code" ] ||
    cannot_run "the version code $version_code is not higher than $published_code, the one of the version ${tag#v}"
done

mkdir -p "$output"
printf '%s\n' "$version" >"$output/version"
printf '%s\n' "$version_code" >"$output/version-code"
printf '%s\n' "$notes" >"$output/notes.md"

printf 'Version: %s\nVersion code: %s\nNotes (%s):\n\n%s\n' "$version" "$version_code" "$output/notes.md" "$notes"
