# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
Yes, but gradually. The code base currently uses three styles:

- Store uses the active record pattern: the entity extends PanacheEntity and queries itself.
- Product uses a repository, but the REST resource works directly with the entity.
- Warehouse uses a repository behind a port (WarehouseStore), with a domain model separate from
  the DbWarehouse entity.

I would first move Store to a repository. Static calls such as Store.findById tie the resource to
the database, which makes it harder to test, and a second style for the same job costs every new
developer time. It is a small change, and Product and Store would then look the same.

I would not give Product and Store the full Warehouse structure. Ports and a separate domain model
pay off for Warehouse because it has real rules: location limits, stock matching and replacement.
I could unit test all of those without a database. For plain CRUD, the same structure would mostly
be code that copies fields. If Store or Product gains real rules, that is the time to move it.

I would also change two things that matter more than the style:

- The API returns the Store and Product entities directly, so a column change silently changes the
  API. I would add request and response objects.
- The schema is dropped and recreated at every start. Before real use I would introduce Flyway
  migrations.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
OpenAPI first (Warehouse)
+ The contract is agreed before the code, so consumers can start early and generate clients.
+ Documentation can't drift far from the code, because the interface is generated from the file.
+ Breaking changes are visible when the YAML file is reviewed.
- More build tooling, and generated code you can't adjust. I ran into this: the spec says creation
  returns 201, but the generated method returns the bean, which gives 200. I had to set the status
  separately, and only a test revealed it.
- Generated beans have to be mapped to the domain model.

Code first (Product, Store)
+ Fast and simple, with full control over the response.
+ Little ceremony for a small or internal API.
- No contract unless you generate one, and it is easy to break a consumer without noticing.
- Conventions drift. Here Product and Store return 422 for invalid input, while Warehouse uses 400.

My choice would be OpenAPI first for any API used by another team or system, which I expect applies
to all three here. For a small internal API, I would write the code first and generate the
specification from it with quarkus-smallrye-openapi, then compare it in CI to catch breaking
changes. Above all, I would pick one approach per application, because mixing them gives consumers
an inconsistent API.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
I would put the effort where a mistake is expensive and likely, in this order:

1. Unit tests for the business rules: creating, replacing and archiving warehouses. They run in
   milliseconds, so every rule and its limits can be covered.
2. API tests against a real PostgreSQL for what unit tests can't show: transactions, constraints,
   status codes and JSON. The most valuable ones here check that the legacy system is called only
   after a commit and never after a rollback, and that simultaneous requests can't exceed a
   location's limit. An in-memory database would not prove either.
3. A few tests of the packaged application, to check that it starts and its main flow works.

I would spend little time on getters, generated code and simple CRUD beyond one happy path and the
main errors. With more time I would add contract tests for the legacy integration, and a load test
once real traffic figures are known.

To keep coverage effective over time:

- The GitHub Actions pipeline runs every test on each push and pull request, and fails when line or
  branch coverage is below 80%. Generated code is excluded so it doesn't distort the number.
- Coverage shows what was never run, not whether the checks are any good. In reviews I would ask
  which test fails if a rule is removed, and occasionally run mutation testing (PIT) on the rules.
- Every bug fix starts with a test that reproduces it.
- The suite has to stay fast and reliable. A flaky test gets fixed straight away, because people
  stop trusting a suite that fails at random.
```
