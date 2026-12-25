# Development Environment Audit Report

**Project:** Real Estate Management System (Advanced Programming Assignment)  
**Audit Date:** December 16, 2026  
**Audit Type:** Read-only inspection (no software installed, modified, or removed)

---

## A. System Information

| Property | Observed Value |
| :--- | :--- |
| **Operating System** | Microsoft Windows 11 Pro (Version `10.0.26300`, Display Version `26H2`, Build `26300`) |
| **System Architecture** | 64-bit (`x86_64` / `amd64`) |
| **User `JAVA_HOME`** | `C:\Users\user\AppData\Local\Programs\jdk-17` (Exists: Eclipse Adoptium Temurin JDK `17.0.14+7`) |
| **System `JAVA_HOME`** | `C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot\` (**Broken — directory does not exist**) |
| **Active Shell `JAVA_HOME`** | `C:\Users\user\AppData\Local\Programs\jdk-17` (User variable overrides System variable) |
| **`MAVEN_HOME` / `M2_HOME`** | Not set |
| **`PATH_TO_FX` / `JAVAFX_HOME`** | Not set |
| **`java` / `javac` in `PATH`** | **Not Working** — neither `java` nor `javac` resolves in `PATH` |
| **Other JDKs Found on Disk** | • `C:\Program Files\Apache NetBeans\jdk` — Eclipse Adoptium Temurin JDK `26.0.2+10` (IDE-bundled)<br>• `C:\Program Files\Android\Android Studio*\jbr` — JetBrains Runtime `25.0.3` (IDE-bundled for Android Studio) |

---

## B. Technology Verification Table

> **Note:** Tools installed globally on the OS are distinguished from Java/Spring/driver libraries that are resolved per-project via Apache Maven (`pom.xml`).

| Technology | Installed | Version | Configuration | Status |
| :--- | :--- | :--- | :--- | :--- |
| **Java JDK 25** | No *(only JDK 17.0.14 via `JAVA_HOME`; NetBeans bundles JDK 26.0.2; Android Studio bundles JBR 25.0.3)* | None standalone *(17.0.14 active in `JAVA_HOME`)* | **Not Working** — `java` and `javac` are not in `PATH`; System `PATH` & `JAVA_HOME` point to deleted `jdk-17.0.19.10-hotspot` directories | **Missing** |
| **IntelliJ IDEA** *(Alt: Apache NetBeans / VS Code)* | **IntelliJ:** No<br>**Apache NetBeans:** Yes<br>**VS Code:** Yes | **NetBeans:** 31 *(File/Product ver `101.4.0.0`)*<br>**VS Code:** `1.148.0` (x64) | **IntelliJ:** N/A<br>**NetBeans:** Working (`C:\Program Files\Apache NetBeans\bin\netbeans64.exe`, includes Java/JavaFX/Maven modules)<br>**VS Code / Antigravity IDE:** Available | **Missing (IntelliJ)** / **Ready (Alt: NetBeans 31)** |
| **JavaFX** | No *(not installed as standalone SDK; not cached in `.m2\repository\org\openjfx`)* | None | **Not Working** locally (`PATH_TO_FX`/`JAVAFX_HOME` unset; `javafx.*` modules not in JDK); **Downloadable via Maven** (`org.openjfx`) once Maven works | **Missing (Local SDK)** / **Maven-resolvable** |
| **JavaFX Scene Builder** | No | None | **Not Working** — no executable found in `Program Files`, `AppData`, Registry, Start Menu, or `PATH` | **Missing** |
| **Spring Boot Readiness** | Library *(cached in `.m2`)* | `3.2.5`, `3.3.5` cached in `.m2` | **Not Working** globally — requires working `mvn` in `PATH` and compatible JDK (note: JDK 25 requires Spring Boot 3.5+ / 4.0+) | **Partially Ready** *(Maven-managed)* |
| **Apache Maven** | **Global:** No *(stale `PATH` entry)*<br>**NetBeans-bundled:** Yes | **Bundled:** `3.9.16` | **Not Working** in `PATH` (`C:\Users\user\Downloads\apache-maven-3.9.15-bin\apache-maven-3.9.15\bin` does not exist; `mvn -version` fails); bundled `mvn.cmd` in NetBeans works directly | **Missing (Global)** / **Bundled in NetBeans** |
| **MySQL Community Server** | Yes | `8.0.44` (`Win64 x86_64`) | **Partially Working** — `MySQL80` Windows service is **Running** (`Automatic`) and listening on ports `3306` & `33060`, but `mysql.exe` CLI client is missing from `bin\` and `MySQL Server 8.0\bin` is not in `PATH` | **Partially Ready** |
| **MySQL Workbench** | No *(broken registry/shortcut remnants only)* | Registry lists `8.0.45` | **Not Working** — `C:\Program Files\MySQL\MySQL Workbench 8.0 CE\` does not exist on disk; Start Menu shortcut target is empty | **Missing** |
| **MySQL Connector/J** | Library *(cached in `.m2`)* | `8.3.0` cached in `.m2` | **Working** as a Maven dependency (`com.mysql:mysql-connector-j:8.3.0` present in `C:\Users\user\.m2\repository`); downloadable via Maven | **Ready (via Maven)** |
| **JDBC Availability** | Yes *(JDK API + cached driver)* | `java.sql@17.0.14` (and `26.0.2` in NetBeans JDK) | **Working** at API/driver level (`java.sql`, `java.sql.rowset` modules present; `spring-boot-starter-jdbc` & `mysql-connector-j` cached); depends on fixing JDK 25 & Maven | **Ready (Library/API)** |
| **Git** | Yes | `2.55.0.windows.5` | **Working** — `git --version` succeeds via `PATH` (`C:\Program Files\Git\cmd\git.exe`); `user.name` and `user.email` are configured | **Ready** |
| **HTML, CSS & JavaScript Readiness** | Yes | **Node.js:** `v24.19.0`<br>**npm:** `11.17.0` | **Working** — `node` and `npm` work via `PATH`; VS Code (`Live Server`, `Prettier`, `HTML Preview`, `JavaScript Snippets`) and NetBeans `webcommon` available | **Ready** |
| **Thymeleaf Readiness** | Library *(cached in `.m2`)* | `3.1.2.RELEASE` (`thymeleaf`, `thymeleaf-spring6`) & Starter `3.3.5` | **Partially Working** — Maven artifacts cached in `.m2`, but building/running requires working Maven (`mvn`) and compatible JDK | **Partially Ready** *(Maven-managed)* |

---

## C. Missing Technologies

1. **Java JDK 25 (Standalone System JDK):** No standalone JDK 25 is installed for command-line/Maven/IDE project use. Only JDK `17.0.14+7` is active in User `JAVA_HOME` (and IDE-bundled JDKs exist inside NetBeans `26.0.2` and Android Studio JBR `25.0.3`).
2. **IntelliJ IDEA:** Not installed (Apache NetBeans 31 and VS Code / Antigravity IDE are present as alternatives).
3. **JavaFX SDK & Local Cache:** No standalone JavaFX SDK is installed on disk, and `org.openjfx` artifacts are not yet cached in `C:\Users\user\.m2\repository`.
4. **JavaFX Scene Builder:** Not installed anywhere on the system.
5. **Global Apache Maven:** Standalone Maven referenced in User `PATH` (`apache-maven-3.9.15`) is missing from `Downloads`. (Only NetBeans' internal Maven `3.9.16` exists.)
6. **MySQL Workbench 8.0 CE:** Files are missing from `C:\Program Files\MySQL\MySQL Workbench 8.0 CE\` despite orphaned Registry and Start Menu entries.
7. **MySQL Command-Line Client (`mysql.exe`):** Absent from `C:\Program Files\MySQL\MySQL Server 8.0\bin\` (only `mysqld.exe` and runtime DLLs are present).

---

## D. Configuration Problems

1. **Broken Java `PATH` and Conflicting `JAVA_HOME` Variables:**
   - **System `PATH`** starts with two directories that do not exist:
     - `C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot\bin`
     - `C:\Program Files\Eclipse Adoptium\jdk-17.0.19.10-hotspot\bin` *(still has an orphaned MSI registry key under `HKLM:\SOFTWARE\Eclipse Adoptium\JDK\17.0.19.10`)*
   - **System `JAVA_HOME`** points to `C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot\` (does not exist).
   - **User `JAVA_HOME`** points to `C:\Users\user\AppData\Local\Programs\jdk-17` (valid Temurin `17.0.14+7`), **but `%JAVA_HOME%\bin` is missing from `PATH`**, causing `java -version` and `javac -version` to fail in terminals.
2. **Broken Global Maven `PATH` Entry:**
   - **User `PATH`** references `C:\Users\user\Downloads\apache-maven-3.9.15-bin\apache-maven-3.9.15\bin`, which does not exist on disk. `MAVEN_HOME` / `M2_HOME` are not set, causing `mvn -version` to fail in terminals.
3. **Orphaned MySQL Workbench Installation:**
   - Windows Registry (`HKLM:\SOFTWARE\MySQL AB\MySQL Workbench 8.0 CE` and `Uninstall`) and Start Menu (`MySQL Workbench 8.0 CE.lnk`) still reference `C:\Program Files\MySQL\MySQL Workbench 8.0 CE\` (`8.0.45`), which does not exist on disk.
4. **Incomplete MySQL Binaries & Missing `PATH` Entry:**
   - `MySQL80` server service (`mysqld.exe` 8.0.44) is running and listening on port `3306`, but `mysql.exe` is missing from `C:\Program Files\MySQL\MySQL Server 8.0\bin\`, and `bin\` is not in `PATH`, preventing CLI database verification (`mysql --version`).
5. **JDK 25 vs. Cached Spring Boot Version Compatibility:**
   - The local `.m2` repository has Spring Boot `3.2.5` and `3.3.5` cached. If the project targets **Java JDK 25**, note that Spring Boot `3.2.x` / `3.3.x` do not support Java 25 bytecode — the project's `pom.xml` will need a Spring Boot version that supports JDK 25 (e.g., Spring Boot `3.5.x` or `4.0.x`), or use JDK 17/21 if constrained to Spring Boot `3.3.5`.
6. **VS Code Java Tooling Incomplete:**
   - VS Code has `vscjava.vscode-java-debug` installed, but lacks the full Extension Pack for Java (`vscjava.vscode-java-pack`), whereas Antigravity IDE has the full Java pack installed and Apache NetBeans 31 is natively configured for Java/Maven.

---

## E. Recommended Actions (Prioritized Plan)

> **Note:** No changes have been made yet. Please review and approve before executing any of these steps.

1. **Install Java JDK 25 & Clean Up Java Environment Variables (High Priority):**
   - Download and install **Eclipse Adoptium Temurin JDK 25** (or Oracle JDK 25, Windows x64 `.msi`) with *"Set JAVA_HOME"* and *"Add to PATH"* enabled.
   - Remove the two stale `jdk-17.0.19.10-hotspot` entries from System `PATH` and update System/User `JAVA_HOME` to point to the new JDK 25 path (ensuring `%JAVA_HOME%\bin` is in `PATH`).
   - Verify with `java -version` and `javac -version`.
2. **Install Standalone Apache Maven & Fix `PATH` (High Priority):**
   - Download **Apache Maven 3.9.x** binary zip and extract it to a permanent location (e.g., `C:\Program Files\Apache\maven` or `C:\tools\apache-maven`), rather than `Downloads`.
   - Remove the broken `C:\Users\user\Downloads\apache-maven-3.9.15-bin\...` entry from User `PATH`.
   - Set `MAVEN_HOME` and add `%MAVEN_HOME%\bin` to `PATH`.
   - Verify with `mvn -version` (confirming it reports Java 25).
3. **Repair / Reinstall MySQL Workbench 8.0 CE & MySQL Shell / Client (High Priority):**
   - Launch **MySQL Installer - Community** (installed under `C:\Program Files (x86)\MySQL\MySQL Installer for Windows`) to repair/reinstall **MySQL Workbench 8.0 CE** and ensure the **MySQL Command Line Client (`mysql.exe`)** / MySQL Shell is installed.
   - Optionally add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to `PATH`.
   - Verify `mysql --version` and test connecting to the running `MySQL80` service on `localhost:3306`.
4. **Install JavaFX Scene Builder (Medium Priority — if building a JavaFX Desktop UI):**
   - Download and install **Gluon Scene Builder** for Windows x64 (compatible with Java 25 / JavaFX 21–25).
   - Link the Scene Builder executable path inside your chosen IDE (IntelliJ IDEA or Apache NetBeans).
5. **Install IntelliJ IDEA (Optional / Preference-based):**
   - If you prefer IntelliJ IDEA over Apache NetBeans 31 (already installed and functional), install **IntelliJ IDEA Community Edition** (or Ultimate if using a student JetBrains license for enhanced Spring Boot/Thymeleaf/Database tooling).
6. **Resolve JavaFX, Spring Boot, Thymeleaf, and Connector/J via Maven (Project Setup Phase):**
   - Add `org.openjfx:javafx-controls` / `javafx-fxml` (for JavaFX) or `org.springframework.boot:spring-boot-starter-web`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-data-jpa`, and `com.mysql:mysql-connector-j` in `pom.xml`.
   - If using **JDK 25** with Spring Boot, select a Spring Boot version supporting Java 25; if using **JavaFX without Maven**, also download the **JavaFX 25 SDK** and configure `PATH_TO_FX`.

---

## F. Final Readiness Assessment

### **Classification: NOT READY**

**Summary Justification:**  
While several supporting components are already present and working — **Git 2.55.0**, **Node.js 24.19.0 / npm 11.17.0**, **Apache NetBeans 31**, **MySQL Server 8.0.44** (service `MySQL80` running on port `3306`), and cached Maven libraries (`spring-boot` 3.2.5/3.3.5, `thymeleaf` 3.1.2, `mysql-connector-j` 8.3.0) — the PC cannot yet build or run the required stack from the command line or complete database/UI workflows because:
1. **Java JDK 25** is not installed as a system JDK, and `java`/`javac` fail in `PATH`.
2. **Apache Maven** is missing/broken in `PATH`.
3. **JavaFX** and **JavaFX Scene Builder** are missing.
4. **MySQL Workbench** is broken (files missing despite registry entries) and `mysql.exe` CLI is absent.
5. **IntelliJ IDEA** is not installed (though **Apache NetBeans 31** is available as a working Java IDE).

Please review this report and let me know how you would like to proceed before I recommend specific downloads or apply any configuration changes.
