# DentalSoft-G2 (DentalPro)

A Java 25 desktop application (Swing + JDBC/MySQL) for managing a dental practice.

---

## 1. Quick Start — Database (Podman / Docker Compose)

Everyone on the team can spin up a pre-configured **MySQL 8.4** container with `dentalProAuthDB` and `src/main/resources/db/schema.sql` in a single command (no `.env` edits needed):

```sh
# Using Podman (Linux / NixOS):
podman compose up -d

# Or using Docker Desktop (Windows / macOS / Linux):
docker compose up -d
```

To reset all tables and demo seed data after editing `src/main/resources/db/schema.sql`:

```sh
podman compose down -v && podman compose up -d
# (or: docker compose down -v && docker compose up -d)
```

> **Using your own local MySQL / XAMPP instead of a container?**
> Update `target/application.properties` (or `src/main/resources/application.properties`) with your database URL, username, and password, then import `src/main/resources/db/schema.sql`.

---

## 2. Build, Test, Containerize & Launch

Install **Java 25** and **Maven** (or run `nix develop` on NixOS):

```sh
# Compile, run tests & build shaded JAR:
mvn clean verify

# Launch the application (application.properties is copied next to the JAR in target/):
java -jar target/DentalPro-Auth-1.0-SNAPSHOT.jar

# Run SpotBugs static analysis locally:
mvn compile spotbugs:spotbugs

# Build the container image with Podman (or Docker):
podman build -t dentalsoft-g2 .
```

---

## 3. Team Git Workflow & Branches

Each team member works on their own permanent branch and merges into `main` via Pull Request (requires passing CI checks + `@zakariamastari480-dot` CODEOWNERS review):

| Branch | Role | Protection |
| :--- | :--- | :--- |
| `main` | Main / production branch | PR required, 1 approval + CODEOWNER (`@zakariamastari480-dot`), CI checks (`Maven Build & Test`, `SpotBugs`, `Container Build`), no force-push, no deletion |
| `anas-br` | Anas | No force-push, no deletion |
| `zakaria-br` | Zakaria (`@zakariamastari480-dot`) | No force-push, no deletion |
| `hiba-br` | Hiba | No force-push, no deletion |
| `hind-br` | Hind | No force-push, no deletion |
| `fati-br` | Fati | No force-push, no deletion |

### Initial Repository & Branch Setup (run once by `@zakariamastari480-dot`)

```sh
# 1. Initialize git on main and make the initial commit:
git init -b main
git add .
git commit -m "chore: initial DentalPro base, Podman/Compose, and CI setup"

# 2. Add your GitHub remote and push main:
git remote add origin https://github.com/zakariamastari480-dot/<repo-name>.git
git push -u origin main

# 3. Create and push all team branches from main:
for br in anas-br zakaria-br hiba-br hind-br fati-br; do
  git branch "$br" main
done
git push -u origin anas-br zakaria-br hiba-br hind-br fati-br
```

### Applying Branch Protection Rulesets on GitHub

Ready-to-import GitHub Repository Rulesets are included in `.github/rulesets/`:
- `.github/rulesets/main-protection.json`
- `.github/rulesets/team-branches-protection.json`

Import them in **GitHub → Repository Settings → Rules → Rulesets → New ruleset → Import a ruleset** (or with `gh api` while logged in as `@zakariamastari480-dot`):

```sh
gh api --method POST repos/zakariamastari480-dot/<repo-name>/rulesets --input .github/rulesets/main-protection.json
gh api --method POST repos/zakariamastari480-dot/<repo-name>/rulesets --input .github/rulesets/team-branches-protection.json
```

### Daily Team Workflow

```sh
# 1. Switch to your assigned branch:
git fetch origin
git checkout <your-branch>

# 2. Sync latest main before starting new work:
git fetch origin
git merge origin/main
git push origin <your-branch>

# 3. Commit, push to your branch, and open a Pull Request into main:
git add .
git commit -m "feat: describe your change"
git push origin <your-branch>
```
