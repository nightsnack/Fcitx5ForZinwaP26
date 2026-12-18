set -eu
# Clang with the LLVM linker. Undefined bionic symbols resolve in app_process.
"${CC:-clang}" --target=aarch64-linux-android30 -fuse-ld=lld -O2 -ffreestanding -fPIC -fno-stack-protector -shared -nostdlib -Wl,-z,max-page-size=16384,-soname,libp26touch.so -x c - -x none -Wl,--no-undefined -lc -o "$1"
