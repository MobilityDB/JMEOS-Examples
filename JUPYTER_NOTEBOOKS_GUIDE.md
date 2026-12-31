# JMEOS — Jupyter Notebooks Guide

This guide covers how to run the notebooks of the folder `notebooks`, the three that the examples of
Python, JavaScript, Go and Rust also have, and how to create new ones from scratch.

---

## Table of Contents

1. [Environment setup](#1-environment-setup)
2. [rapaio-jupyter-kernel constraints](#2-rapaio-jupyter-kernel-constraints)
3. [The notebooks](#3-the-notebooks)
4. [Creating a new notebook](#4-creating-a-new-notebook)
5. [Common pitfalls and solutions](#5-common-pitfalls-and-solutions)

---

## 1. Environment setup

### Prerequisites

- Docker Desktop installed (Windows: https://www.docker.com/products/docker-desktop/)
- The JMEOS-examples repository cloned locally

### Starting the container

```powershell
docker run -it --name jupyter-jmeos -p 8888:8888 `
  -v "C:\path\to\JMEOS-examples:/workspace" `
  eclipse-temurin:22-jdk bash
```

Replace `C:\path\to\JMEOS-examples` with your actual path to the examples repository.

### Installing Jupyter inside the container

```bash
apt-get update && apt-get install -y python3 python3-pip wget
pip3 install jupyterlab --break-system-packages
```

### Installing the Java kernel

```bash
cd /tmp
wget https://github.com/padreati/rapaio-jupyter-kernel/releases/download/4.0.0/rapaio-jupyter-kernel-4.0.0.jar
java -jar rapaio-jupyter-kernel-4.0.0.jar -i -auto
jupyter kernelspec list   # should show "rapaio-jupyter-kernel"
```

> Version **4.0.0** runs on Java 17 and above.

### Compiling libmeos.so (inside the jupyter container)

The notebooks load libmeos.so from `/workspace/src`, which the repository does not carry:
build it from MobilityDB, whose C functions `src/jar/JMEOS-fat.jar` calls. The native MEOS library
must be compiled for Linux. The notebooks read their data from the same clone, in
`/usr/local/src/MobilityDB/meos/examples/data`, the data every binding's examples share.
This only needs to be done once.
```bash
apt-get install -y git cmake gcc g++ libgeos-dev libproj-dev libjson-c-dev libssl-dev libgsl-dev

cd /usr/local/src
git clone --depth 1 https://github.com/MobilityDB/MobilityDB.git
cd MobilityDB
mkdir build && cd build
cmake .. -DMEOS=ON -DCMAKE_BUILD_TYPE=Release
make -j$(nproc)
cp libmeos.so /workspace/src/libmeos.so
```

Verify the library is correctly built:
```bash
nm -D /workspace/src/libmeos.so | grep meos_initialize_timezone
# Expected output: T meos_initialize_timezone
# T = defined (exported symbol). U = undefined (missing — rebuild needed).
```

### Building the JMEOS fat JAR

The fat JAR (`src/jar/JMEOS-fat.jar`) is already included in the JMEOS-examples repository.
It bundles all Java dependencies (jnr-ffi, etc.) into a single file,
avoiding the `%maven` limitations of the rapaio-jupyter-kernel.

If you need to rebuild it from the latest JMEOS sources, run the following
from the **JMEOS** repository (not the examples repository):
```bash
mvn package -pl jmeos-core -am -DskipTests
```
Then copy `jar/JMEOS-fat.jar` into the `src/jar/` folder of the examples repository.

### Starting Jupyter

```bash
cd /workspace
jupyter lab --ip=0.0.0.0 --port=8888 --allow-root --no-browser
```

Open `http://127.0.0.1:8888`.

### Resuming an existing session

```bash
docker start -ai jupyter-jmeos
cd /workspace
jupyter lab --ip=0.0.0.0 --port=8888 --allow-root --no-browser
```

> Compiling `libmeos.so` only needs to be done once: it stays in `/workspace/src`.
> After a kernel crash
>   - manually rerun all cells before the failing cell
>   - or use **Run > Run All Cells** to restore the full JShell state.

---

## 2. rapaio-jupyter-kernel constraints

The rapaio-jupyter-kernel executes cells as JShell snippets. Several rules differ from a standard Java class and are easy to overlook.

### `%jars` must be alone in its cell

```java
// WRONG — mixing %jars with code or comments crashes the kernel
%jars ../src/jar/JMEOS-fat.jar
import types.*;
```

```java
// CORRECT — %jars in its own cell, imports in the next cell
%jars ../src/jar/JMEOS-fat.jar
```

### `%maven`

I've used a pre-built fat JAR loaded with `%jars` since I couldn't make `%maven` work but you could also try it out instead.

### Top-level method declarations

JShell supports top-level method declarations (no surrounding class needed).

```java
// top-level method
double kilometers(TGeomPoint trip) {
    return trip.length() / 1000;
}
```

### State is lost after a kernel crash

Every variable, record, and method is held in the JShell session.
A kernel crash wipes everything. Use **Run > Run All Cells** to restore or re-run every cell before the crashing one.

---

## 3. The notebooks

| Notebook | What it does |
|---|---|
| `01-getting-started.ipynb` | Builds a trip, computes with it and draws it |
| `02-ais.ipynb` | Assembles, draws and stores the trips of ships |
| `03-berlinmod.ipynb` | Draws the trips of BerlinMOD, their part in each commune and the tiles of a grid |

They call the classes of JMEOS, which find `libmeos.so` in the directories of `LD_LIBRARY_PATH`. They
read their data from the examples of MobilityDB, `../../MobilityDB/meos/examples` when
`MEOS_EXAMPLES` names no other folder, and `02-ais.ipynb` stores the trips in the database that
`DATABASE_URL`, a JDBC URL, names. The variables are set before Jupyter starts:

```bash
export LD_LIBRARY_PATH=/workspace/src
export MEOS_EXAMPLES=/usr/local/src/MobilityDB/meos/examples
export DATABASE_URL="jdbc:postgresql://localhost:5432/test?user=postgres"
jupyter lab notebooks
```

A cell draws an SVG image by ending with its value as a `DisplayData` of the kernel, since `display`
knows no SVG:

```java
DisplayData svg(String image) {
    DisplayData data = DisplayData.fromText("An SVG image");
    data.putData("image/svg+xml", image);
    return data;
}
```

The CI runs the three notebooks and fails when one prints other lines than those it holds.

---

## 4. Creating a new notebook

A notebook starts with these cells, as `02-ais.ipynb` does:

```java
// Cell 1: %jars, alone in its cell
%jars ../src/jar/JMEOS-fat.jar

// Cell 2: the classes of JMEOS, the session of MEOS and its errors
import functions.MeosErrorHandler;
import types.*;

import static functions.GeneratedFunctions.*;

Locale.setDefault(Locale.US);
meos_initialize_timezone("UTC");
meos_initialize_error_handler(new MeosErrorHandler());
```

---

## 5. Common pitfalls and solutions

| Problem | Symptom | Fix |
|---|---|---|
| `%jars` mixed with code | Kernel crash on the first cell | Put `%jars` alone in its own cell |
| Locale with a decimal comma | Coordinates contain commas, WKT rejected | Call `Locale.setDefault(Locale.US)` |
| Two values with different SRIDs | `Operation on mixed SRID` | Give both values one SRID, with `transform` when their coordinates differ |
| State lost after a crash | Variables undefined in later cells | Run > Run All Cells |
