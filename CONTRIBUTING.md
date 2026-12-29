# Contributing to NEXUS INDUSTRIES X

Contributions, bug reports, balance improvements, and translations are welcome!

## Development Setup
1. Install **JDK 25**.
2. Clone the repository and run:
   ```bash
   ./gradlew build
   ```
3. To regenerate textures, models, recipes, and docs after updating `MachineSpec.java`:
   ```bash
   python3 scripts/generate_assets.py
   python3 scripts/generate_docs.py
   ```
4. Ensure all JUnit 5 tests in `src/test/java/` pass before opening a pull request.
5. Never introduce arbitrary script/code execution in automation rules or blueprints.
