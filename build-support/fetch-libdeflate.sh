#!/bin/bash
# Makes ./libdeflate a checkout of the libdeflate commit the natives are built against.
# Run from the repository root.

set -e

LIBDEFLATE_COMMIT=d168ceba9e89e6db03f463dfb0b05e1cf5dd2cf3 # v1.27

if [ ! -d libdeflate ]; then
  echo "Cloning libdeflate..."
  git clone --no-checkout https://github.com/ebiggers/libdeflate.git
  git -C libdeflate checkout --quiet --detach "$LIBDEFLATE_COMMIT"
fi
