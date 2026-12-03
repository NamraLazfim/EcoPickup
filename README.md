# EcoPickup – Community Waste and Recycling Manager

CSC61204 Software Construction, Group 4, Scenario 3 (SDG 11.6).

EcoPickup lets Petaling Jaya residents book recycling and bulky-waste pickups, lets collectors log completed collections, and awards residents reward points. MBPJ administrators assign pickups, set the reward rule and run recycling campaigns.

## Packages

| Package | Classes | Role |
| --- | --- | --- |
| `com.ecopickup.model` | User, Resident, Collector, PickupRequest (+ Builder), CollectionRecord, RewardAccount, Address, MaterialType, PickupStatus | Domain model (core logic) |
| `com.ecopickup.reward` | RewardStrategy, PerKilogramReward, FlatRateReward, CampaignBonusReward | Reward rules (Strategy pattern) |
| `com.ecopickup.service` | PickupService, AuthService, Account, Role, PasswordHasher, PointsEntry, MaterialStat | Business logic and sign-in |
| `com.ecopickup.api` | AddressService, NominatimAddressService, AddressLookupException, JsonFields | Address lookup through OpenStreetMap Nominatim |
| `com.ecopickup.gui` | MainFrame, PickupController, AuthController, BookingPanel, PickupListPanel, CollectorTaskPanel, AdminDashboardPanel, RewardSettingsPanel and supporting panels | Java Swing GUI (MVC view and controller) |

## Design patterns

- **Builder**: `PickupRequest.Builder` takes the required details (resident, address, material, preferred date) in its constructor, chains the optional ones (estimated weight, notes, access instructions), and checks everything in `build()`.
- **Strategy**: `PickupService` holds a `RewardStrategy`. The admin can switch between per-kilogram, flat-rate and campaign-bonus rules at runtime through `setRewardStrategy()`, without changing any other class.

## Build and run

Requires Java 17+ and Maven (or open the folder as a Maven project in IntelliJ or NetBeans).

```
mvn compile               # build
mvn checkstyle:check      # clean-code rules from config/checkstyle.xml (Checkstyle 9.3)
mvn verify                # unit tests and the JaCoCo 75% line-coverage check
mvn package               # builds the executable jar: target/EcoPickup.jar
```

To start the app from the executable jar (Java 17 or later must be installed):

```
java -jar target/EcoPickup.jar
```

On Windows you can also double-click `EcoPickup.jar`. From an IDE, run `com.ecopickup.gui.MainFrame`.

The app starts with demo data. Every demo account uses the password `password123`:

| Role | Email |
| --- | --- |
| MBPJ administrator | admin@gmail.com |
| Resident | resident@gmail.com, resident2@gmail.com |
| Collector | collector@gmail.com, collector2@gmail.com |

Address lookup needs an internet connection. If Nominatim can't be reached, the booking is saved with the address marked as unverified.

## Example

```java
PickupService pickupService = new PickupService(new PerKilogramReward());
Address address = addressService.lookup("12 Jalan SS2/24, Petaling Jaya");

PickupRequest request = new PickupRequest.Builder(resident, address, MaterialType.PLASTIC, LocalDate.now().plusDays(2))
        .estimatedWeight(12.5)
        .notes("Gate code 1234")
        .build();
pickupService.submitRequest(request);
pickupService.assignCollector(request.getId(), collector);
int points = pickupService.completePickup(request.getId(), 5.0);   // 5 kg plastic = 50 points
```

## Where input is validated

- **Controllers** (`PickupController`, `AuthController`) check the format of what was typed, for example that the weight is a number, and turn every error into a message for the user.
- **The model** enforces the business rules: `PickupRequest.Builder.build()` checks the required details, the date and the weight, and `PickupStatus` allows only valid status changes.
- **The services** reject duplicates: `PickupService` refuses a second booking for the same material on the same date.

## Tests and coverage

The unit tests are in `src/test/java` and use JUnit 5.10.2: 36 test methods, 58 runs once each parameterized input is counted (report section 4.2 and Appendix A).

- `mvn verify` runs them and fails if JaCoCo line coverage drops below 75%. The report is written to `target/site/jacoco/index.html`.
- Coverage is measured for the `model`, `service`, `reward` and `api` packages. The `gui` package is left out and checked by the system tests in report section 5.3.
- The address-lookup tests use a local stand-in server, so no request is sent to the real Nominatim API.

### Known limitation (deliberately failing test)

`PickupServiceTest.submitRequest_sameResidentIdDifferentInstance_rejectsDuplicate` (UT-30) shows that a duplicate booking is not detected when the same resident is represented by two different `Resident` objects, because the check compares objects rather than ids. It is tagged `known-limitation` and skipped in normal runs so the build stays green. To run it on its own and see it fail:

```
mvn test -Dgroups=known-limitation -DexcludedTestGroups= -Djacoco.skip=true
```

## Continuous integration

GitHub Actions (`.github/workflows/ci.yml`) runs on every push to `main` and every pull request into `main`. It runs Checkstyle, the unit tests and the JaCoCo 75% check on Java 17, and uploads the JaCoCo report as a build artifact. Pull requests are merged only after this check passes.