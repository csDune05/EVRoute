# Charging and routing database migrations

Charging and routing use Spring Boot's Flyway integration before Hibernate `ddl-auto=validate`.
`open-in-view` remains disabled. Each service uses only its own database. Flyway history is
`public.flyway_schema_history` in both databases; graph and read-model tables remain in `routing`.

## Migration inventory

| Service | Fresh schema baseline | Existing SQL retained | Adoption version | Next guard |
|---|---|---|---|---|
| charging-infrastructure-service | `B3__charging_schema_baseline.sql` | V2 outbox, V3 bookable pilot | 3 | V4 verifies catalog prerequisites |
| routing-service | `B2__routing_schema_baseline.sql` | V1 read-model, V2 bookable | 2 | V3 verifies routing prerequisites |

The baseline migrations contain the reviewed PostgreSQL 18 schema: enums, generated spatial columns,
tables, constraints, indexes, functions and triggers. They contain **no station, user or road-graph rows**.
Do not rename, reformat or edit an applied migration to resolve a checksum error. Add a new version.
Do not enable `baseline-on-migrate`, `clean`, `ddl-auto=update`, or `create-drop` on existing data.

Flyway chooses the latest B migration for a new database and applies subsequent versions. An explicit
`baseline` on an existing database records history without replaying earlier SQL. These are different
operations. See [Flyway baseline migrations](https://documentation.red-gate.com/fd/baseline-migrations-273973336.html)
and [baseline command](https://documentation.red-gate.com/flyway/reference/commands/baseline).

## New databases

1. Provision an empty service-owned PostgreSQL database and credentials. A privileged provisioning
   role must install PostGIS in `public`, and pgRouting for routing; the B scripts also use
   `CREATE EXTENSION IF NOT EXISTS` for a privileged local/test bootstrap. Production runtime roles
   should receive the required privileges through deployment provisioning.
2. Set the service's `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Run the service or the Maven Flyway
   `migrate` goal below. A new charging database reaches version 4; routing reaches version 3.
3. Run `validate`, run migration again (zero pending changes), then confirm application health.
4. Import the version-compatible catalog/reference dataset or prepared `routing` graph separately.
   The schema migration does not download OSM, build topology, compute main components or invent
   station capacity. Import must preserve SRID 4326, valid profile IDs, constraints and
   `is_main_component`; runtime routing never reads the legacy `public.ways` import tables.
5. For a catalog import made after schema creation, retain the dataset's bookable decisions or
   enable stations through the Admin API. V3's historical EVsafe backfill is not rerun on startup.
6. Start broker/relay/consumer, publish a station snapshot internally and compare the station
   read-model with the catalog. Do not route `/internal/**` through the gateway.

Schema/health readiness does not mean the graph or catalog dataset has been loaded. Use an appropriate
data export/import procedure before expecting route queries or reference-data-dependent integration tests.

## Adopting an existing database

Do this once during a controlled deployment, before starting the new application image. Freeze concurrent
schema changes. Preserve a verified backup/restore path; use a test clone first. Record server, database,
schema, extension versions, table/index/constraint inventory, row counts and history status.

1. Build a separate reference database using the fresh migrations with the same PostgreSQL/extensions.
2. Run the read-only comparison from repository root. Supply credentials through `PGPASSWORD` or
   pgpass; do not put passwords in command arguments or committed scripts.

```powershell
powershell -NoProfile -File scripts\Compare-DatabaseSchema.ps1 -Service charging -ReferenceDatabase evroute_r0_charging_test -TargetDatabase evroute_charging_infrastructure
powershell -NoProfile -File scripts\Compare-DatabaseSchema.ps1 -Service routing -ReferenceDatabase evroute_r0_routing_test -TargetDatabase evroute_routing
```

The helper compares ordered pg_dump schema definitions. It excludes history, ownership/privileges,
dump session settings, randomized psql restrict markers and the default `public` schema comment.
It narrowly normalizes equivalent varchar-array-to-text coercions only in three named status CHECKs:
`chk_outbox_events_status`, `ck_station_read_model_status`, `ck_station_read_model_availability_state`.
It does not ignore other constraint changes. Privileges, extension versions and data counts must be
reviewed separately. A differing schema must be investigated, not silently repaired or auto-baselined.

3. Check both the schema comparison and data/backfill effect. A bookable column alone does not prove
   V3's historical data changes happened. Compare the pilot station IDs/flags to the intended dataset;
   preserve later Admin choices instead of blindly rerunning a backfill UPDATE.
4. Set `FLYWAY_URL`, `FLYWAY_USER`, `FLYWAY_PASSWORD` in the current process using the verified target
   credentials. The Maven plugin uses these variables independently of Spring datasource configuration.
   From the corresponding service directory, use the matching baseline version:

```powershell
# charging-infrastructure-service, only after its legacy schema matches
.\mvnw.cmd --batch-mode --no-transfer-progress flyway:baseline flyway:migrate flyway:validate -Dflyway.baselineVersion=3

# routing-service, only after its legacy schema matches
.\mvnw.cmd --batch-mode --no-transfer-progress flyway:baseline flyway:migrate flyway:validate -Dflyway.baselineVersion=2
```

The history marker is followed by a prerequisite guard migration; missing tables, bookable/main-component
columns or required indexes cause a failure. This guard complements the full preflight comparison; it
does not replace it. Never adopt an unrelated database merely because the guard happens to pass.

5. Verify `version`, `type`, `script`, `checksum`, `success` in `public.flyway_schema_history`, repeat
   `migrate`/`validate`, compare data counts and schema again, then rebuild/start the service image.
   Remove temporary password environment variables. Existing migrations below the marker are skipped;
   changing their SQL later is still prohibited by project review policy.

If deployment fails, keep the old image and data backup available. Do not delete migration history,
run `repair` automatically, or drop a live schema to hide failure. Future destructive migrations need
their own reviewed forward/recovery plan. The adoption guards themselves do not update catalog/graph rows.

## Isolated integration verification

`mvn test` runs unit, WebMvc and ArchUnit tests and excludes `@Tag("integration")`. The `integration`
Maven profile activates `application-integration.yml`, which requires explicit test URL/user/password;
it does not fall back to the live datasource when the test variables are missing. Set all three:
`EVROUTE_TEST_DB_URL`, `EVROUTE_TEST_DB_USERNAME`, `EVROUTE_TEST_DB_PASSWORD`.

The migration suite additionally requires these disposable databases, provisioned empty in advance:

| Service | Main/fresh | Legacy simulation | Invalid legacy simulation |
|---|---|---|---|
| charging | evroute_r0_charging_test | evroute_r0_charging_upgrade_test | evroute_r0_charging_invalid_test |
| routing | evroute_r0_routing_test | evroute_r0_routing_upgrade_test | evroute_r0_routing_invalid_test |

Use `jdbc:postgresql://localhost:5432/<main/fresh name>` for each service. The suite only accepts these
exact database names and derives the other two names. It removes **only test history** to simulate an
unmanaged legacy database and drops a test bookable column for the negative case. It never runs clean.
Recreate the disposable legacy/invalid databases before repeating that lifecycle suite. Do not substitute
a live URL. Keep other database users disconnected from these test databases.

```powershell
# From charging-infrastructure-service, test variables set for charging
.\mvnw.cmd verify -Pintegration "-Dtest=DatabaseMigrationIntegrationTest,StationBookablePersistenceIntegrationTest"

# From routing-service, test variables set for routing
.\mvnw.cmd verify -Pintegration "-Dtest=DatabaseMigrationIntegrationTest,StationReadModelSyncIntegrationTest"
```

These targeted tests cover fresh/repeated migration, explicit adoption preserving data, failure on an
incomplete legacy schema, true/false/omitted bookable writes/searches, and routing upsert/filter/replay.
The routing read-model suite loads a tiny transactional graph fixture, not production OSM data.
The rest of the pre-existing spatial/routing integration suite requires its documented catalog/graph
fixtures in a separate restored test database; run the full `verify -Pintegration` only after preparing it.
Successful targeted tests do not imply the full graph integration suite was executed.
