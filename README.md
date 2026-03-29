# Direktdemokrati

A platform for direct democracy, letting citizens follow and vote on parliamentary proposals. Supports Swedish Riksdag and EU Parliament.

- Swedish Riksdag: [direktdemokrati.org](https://direktdemokrati.org)
- EU Parliament: [directvote.eu](https://directvote.eu)

## License

Copyright (C) 2026 direktdemokrati.org

Licensed under the [GNU Affero General Public License v3.0](LICENSE).

## Develop
### Prerequisites
- Java 17
- Maven
- VS Code/VSCodium with "Debugger for Java" extension
- Node/npm
- Python 3
- MySQL 8. Create one quickly in docker with
  ```
  docker run -d --name mysql-direktdemokrati --env MYSQL_ROOT_PASSWORD=password --env MYSQL_DATABASE=DirektDemokrati -p 3306:3306 mysql
  ```

### Debug
1. Install dependencies:

    Python (it is recommended to create a venv first):
    ```
    pip install -r server/requirements.txt
    ```
    Maven:
    ```
    cd server
    mvn clean install -DskipTests
    ```
2. Copy `.env.example` to `.env` at the repository root and fill in the values. Set `PARLIAMENT` to either `sweden` or `eu`.

3. Generate database migrations by running the debug profile "Generate migrations".

4. Run the app using the profile "Run App". Served at http://localhost by default.

### Recompile Tailwind CSS
```
cd server
npm install
npx tailwindcss -i src/main/resources/style/app.css -o src/main/resources/public/app.css --minify
```

For continuous recompilation during development:
```
cd server
npx tailwindcss -i src/main/resources/style/app.css -o src/main/resources/public/app.css --minify --watch
```

Non-tailwind CSS can be added to `src/main/resources/public/style.css` requiring no compilation.

### Running tests
```
./scripts/run-tests.sh           # all tests
./scripts/run-tests.sh sweden    # Sweden-specific tests
./scripts/run-tests.sh eu        # EU-specific tests
```
