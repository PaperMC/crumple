#!/bin/bash
# Makes ./libdeflate a checkout of the libdeflate commit the natives are built against: clones it on
# first use, and fast-forwards an existing checkout after LIBDEFLATE_COMMIT is bumped.
# Run from the repository root.

set -e

LIBDEFLATE_COMMIT=d168ceba9e89e6db03f463dfb0b05e1cf5dd2cf3 # v1.27

if [ ! -d libdeflate ]; then
  echo "Cloning libdeflate..."
  git clone --no-checkout https://github.com/ebiggers/libdeflate.git
  git -C libdeflate checkout --quiet --detach "$LIBDEFLATE_COMMIT"
elif [ "$(git -C libdeflate rev-parse HEAD)" != "$LIBDEFLATE_COMMIT" ]; then
  echo "Updating libdeflate to $LIBDEFLATE_COMMIT..."
  if [ -n "$(git -C libdeflate status --porcelain --untracked-files=no)" ]; then
    echo "libdeflate/ has uncommitted changes; commit, stash or discard them, or remove libdeflate/ to re-clone." >&2
    exit 1
  fi
  # By commit, so checkouts cloned with --single-branch (as before the pin) get it too.
  git -C libdeflate fetch --quiet origin "$LIBDEFLATE_COMMIT"
  if ! git -C libdeflate merge-base --is-ancestor HEAD "$LIBDEFLATE_COMMIT"; then
    echo "libdeflate/ can't fast-forward to $LIBDEFLATE_COMMIT: it has commits of its own (or the pin moved back);" \
      "remove libdeflate/ to re-clone." >&2
    exit 1
  fi
  git -C libdeflate merge --quiet --ff-only "$LIBDEFLATE_COMMIT"
fi
