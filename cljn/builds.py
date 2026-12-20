"""The same build commands serve the application and throughput experiments."""

from prepare import HERE


def compilation(module, cwd, native, coil):
    program = "bench." + module
    coil_exe, cljn_exe = cwd / f"coil-{module}", cwd / "out" / f"cljn-{module}"
    flags = ["-I", HERE, "-L", cwd, "-lsteps"] if module == "interop" else []
    return {
        "coil": ([coil, "build", "-m", program, "-o", coil_exe], coil_exe),
        "cljn": ([*native, "--module-path", cwd / "src", *flags,
                  "--target-dir", cwd / "out", "--name", cljn_exe.name,
                  "compile", program], cljn_exe),
    }


def c_library(cwd):
    path = cwd / "libsteps.dylib"
    return ["clang", "-O3", "-dynamiclib", HERE / "steps.c", "-o", path,
            "-install_name", path]
