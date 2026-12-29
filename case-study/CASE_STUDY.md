# Case Study Scenarios to discuss

## Scenario 1: Cost Allocation and Tracking
**Situation**: The company needs to track and allocate costs accurately across different Warehouses and Stores. The costs include labor, inventory, transportation, and overhead expenses.

**Task**: Discuss the challenges in accurately tracking and allocating costs in a fulfillment environment. Think about what are important considerations for this, what are previous experiences that you have you could related to this problem and elaborate some questions and considerations

**Questions you may have and considerations:**

**Main challenges**
- **Shared costs:** one warehouse can serve several stores, so rent, management and energy don't belong to a single store. Any split is a business choice, not a fact.
- **Different sources and timing:** labour comes from time registration, transport from carrier invoices and overhead from the ledger. An invoice can arrive weeks after the delivery it covers.
- **Level of detail:** cost per order is more useful than cost per warehouse, but it is more expensive to measure.

**How I would approach it**
- Record each cost once, with an amount, currency, category, period, source document and the warehouse or store that caused it.
- Assign direct costs directly. Allocate shared costs with a visible driver, such as labour by hours, storage by space used and transport by shipment weight or distance.
- Keep allocation rules versioned with a start date. When a rule changes, earlier reports must still be reproducible.
- Correct mistakes with a new entry rather than by editing the old one.

**Example:** a warehouse costs €30,000 a month to rent and serves two stores. Split equally, each pays €15,000. Split by space used (70% and 30%), they pay €21,000 and €9,000. The total is the same, but the stores' results look very different, so finance and operations must agree on the rule before anything is built.

**Related experience**
- **GST invoicing system:** I designed and developed validation and database logic for invoices carrying supplier and recipient details, accounting codes and tax amounts. A cost record needs the same discipline: check the required fields and codes when the data enters, because a wrong code is much harder to find in a report later.
- **Payroll management system:** I wrote data access and service classes, and worked on data extraction and loading. The system covered salary structures, shifts, claims and advances. It shows why labour is hard to allocate: the cost of one employee has several parts, and only some of them relate directly to hours worked.
- **CART, a credit appraisal and rating tool:** I developed validation logic and data export. A rating combines several dimensions, so users need to see what is behind the result. The same is true for an allocated cost.

**Questions I would ask**
1. Which decisions will these figures support: pricing, store profitability or closing a warehouse?
2. Which costs matter most today, and which of them can't be explained?
3. Who owns the allocation rules, and who approves a change?
4. How precise must it be? Is cost per warehouse per month enough to start with?

## Scenario 2: Cost Optimization Strategies
**Situation**: The company wants to identify and implement cost optimization strategies for its fulfillment operations. The goal is to reduce overall costs without compromising service quality.

**Task**: Discuss potential cost optimization strategies for fulfillment operations and expected outcomes from that. How would you identify, prioritize and implement these strategies?

**Questions you may have and considerations:**

**Possible strategies**

| Strategy | Expected outcome | Risk to watch |
|---|---|---|
| Serve each store from a better-placed warehouse | Lower transport cost, faster delivery | Stock spread over more places |
| Combine shipments to the same store | Fewer, fuller trips | Slower replenishment |
| Improve use of warehouse capacity | Lower fixed cost per unit | No room for seasonal peaks |
| Match stock to demand | Less money tied up and less waste | Empty shelves |
| Plan labour by expected volume | Less overtime and idle time | Workload and staff turnover |

**Identify:** start from a reliable baseline of cost per warehouse, store and product type. Compare similar warehouses and look for outliers. This depends on Scenario 1, because you can't optimise a cost you can't explain.

**Prioritise:** rank ideas by yearly saving, effort, risk to service and how easily they can be undone. Start with cheap, reversible changes, such as combining shipments, before closing or moving a warehouse.

**Implement:** try one change in one region, set the target and the stop condition beforehand, and compare with a similar region that didn't change. Expand only if the saving is real.

**Protect service quality:** track on-time delivery, stock availability and order accuracy next to cost. A saving that lowers these has only moved the cost elsewhere.

**Link to this system:** the limits on warehouses per store and products per warehouse already restrict the options. It is worth asking what each limit costs, because relaxing one may save more than optimising within it.

**Related experience:** I led delivery of an interactive machine-scheduling application, and contributed to the requirements, database schema and data-flow diagrams of a supply chain platform. Scheduling is a similar problem to warehouse use: capacity is limited, and filling every slot leaves no room for urgent work. That is why I would agree on a target range for warehouse use rather than aim for 100%.

**Questions I would ask**
1. What is the largest cost category, and is it growing faster than volume?
2. Which service levels are promised in contracts, and which are only targets?
3. Which costs are fixed by leases or contracts, and until when?
4. What has already been tried, and why did it stop?

## Scenario 3: Integration with Financial Systems
**Situation**: The Cost Control Tool needs to integrate with existing financial systems to ensure accurate and timely cost data. The integration should support real-time data synchronization and reporting.

**Task**: Discuss the importance of integrating the Cost Control Tool with financial systems. What benefits the company would have from that and how would you ensure seamless integration and data synchronization?

**Questions you may have and considerations:**

**Why it matters:** without integration, operations and finance each keep their own figures and spend time explaining the differences. With it, the company gets:
- one agreed set of figures
- earlier warning when costs run over, instead of at month end
- less manual entry and fewer mistakes
- an audit trail from a report back to the source document

**How I would design it**
- **Define ownership first.** The financial system owns invoices and the ledger. The Cost Control Tool owns operational detail and allocations. Each fact has one owner.
- **Exchange events** for changes such as a cost booked or a warehouse replaced, rather than having systems read each other's databases.
- **Send only committed data.** In this code base, the legacy system is notified only after the store is saved. For financial data I would go further and use a transactional outbox, so a message can't be lost if the application stops.
- **Expect duplicates and failures.** Give each message a unique ID so processing it twice has no effect, retry temporary errors, and put messages that keep failing where someone will look at them.
- **Reconcile daily.** Compare totals per warehouse and period between the systems, and report differences. Sync problems will happen, so the aim is to find them before finance does.

**Is real time needed?** Not everywhere. Cost alerts benefit from data that is minutes old. Closed accounting periods need to be complete and correct, so a daily batch may suit them better and cost less.

**Related experience:** I have worked on a clinical trial platform, where I built Spring Boot microservices and integrated third-party tools for video calls, call recording and data tokenization. I also designed a proof of concept that processes invoices with four cooperating AI agents: classifier, billing, purchase and payment. External services can be slow, unavailable or send unexpected data, so I would plan for failures and validation from the first version. If invoice classification were automated here, I would keep a person approving uncertain or high-value cases.

**Questions I would ask**
1. Which financial systems are involved, and do they offer APIs, events or only file exports?
2. What does "real time" mean to the users: seconds, minutes or the same day?
3. How are corrections handled after a period is closed?
4. Which data is sensitive, such as wages, and who may see it?

## Scenario 4: Budgeting and Forecasting
**Situation**: The company needs to develop budgeting and forecasting capabilities for its fulfillment operations. The goal is to predict future costs and allocate resources effectively.

**Task**: Discuss the importance of budgeting and forecasting in fulfillment operations and what would you take into account designing a system to support accurate budgeting and forecasting?

**Questions you may have and considerations:**

**Why it matters:** warehouse space, contracts and staff are committed months ahead. A forecast shows a shortage or an overspend while there is still time to act.

A budget and a forecast are different things. The budget is the agreed target and stays fixed. The forecast is the current expectation and is updated regularly. Overwriting one with the other hides the difference you want to see.

**What I would take into account**
- **Cost drivers:** forecast volume first, then derive the cost. For example, orders × handling minutes × hourly rate. This explains why a figure changed, which extending last year's total can't do.
- **Fixed, variable and stepped costs:** rent is fixed and transport varies with volume. Reaching the capacity limit is a step, because one more unit may require another warehouse.
- **Seasons and known events:** holidays, promotions, new stores and planned warehouse replacements.
- **Uncertainty:** show a low, expected and high scenario instead of a single exact-looking number.

**What the system needs**
- Cost history by warehouse, category and period, including archived warehouses
- Saved versions of each budget and forecast, with the assumptions and the person who approved them
- A comparison of budget, forecast and actual cost, with alerts above an agreed difference
- A regular measurement of how accurate earlier forecasts were

I would start with a simple driver-based model that the business can check. A machine learning model is worth considering only if it clearly beats that on past data.

**Example:** at 10,000 orders a month, 6 minutes each and €20 an hour, handling costs €20,000. If promotions raise volume by 25%, the forecast becomes €25,000. The manager can see that volume caused it, not poor productivity.

**Questions I would ask**
1. Who will use the forecast, for which decision, and how far ahead?
2. How many years of reliable history are available, and did cost categories change?
3. How is the budget made today, and what goes wrong with it?
4. How large must a difference be before someone should act?

## Scenario 5: Cost Control in Warehouse Replacement
**Situation**: The company is planning to replace an existing Warehouse with a new one. The new Warehouse will reuse the Business Unit Code of the old Warehouse. The old Warehouse will be archived, but its cost history must be preserved.

**Task**: Discuss the cost control aspects of replacing a Warehouse. Why is it important to preserve cost history and how this relates to keeping the new Warehouse operation within budget?

**Questions you may have and considerations:**

**Why keep the cost history**
- **Comparison:** the old warehouse is the baseline that shows whether the replacement delivers the expected savings.
- **Audit and late costs:** financial records must be kept, and invoices for the old warehouse can arrive after it closes.
- **Forecasting:** without history, the new warehouse's first budget is a guess.

**The main risk is the shared Business Unit Code.** After a replacement, the code refers to two warehouses. If costs are stored by code only, their costs get mixed, and the new warehouse may appear over budget because of an old invoice.

**How I would handle it**
- Link each cost to the specific warehouse, and use the code to group them. Reports can then show one warehouse or the whole business unit over time.
- In this implementation, a replacement archives the old warehouse and creates a new record with its own ID and dates. That provides the link that cost records would need.
- Archive and create in one transaction, so the business unit never has zero or two active warehouses.
- Book a late invoice to the warehouse that received the service, based on the service date.

**Keeping the new warehouse within budget**
- Budget the one-off transition separately: moving stock, running two sites, ending the lease and training. Mixing it with running costs makes the first months look worse than they are.
- Expect a start-up period with lower productivity, and agree how long it should last.
- Compare cost per unit rather than total cost, because the capacity may differ.
- Review after 3, 6 and 12 months against the original business case.

**Example:** the old warehouse cost €50,000 a month for 10,000 units, or €5.00 each. The new one costs €54,000 for 12,000 units, or €4.50 each. The total rose by 8%, but the cost per unit fell by 10%. Without the old figures, this would look like an overspend.

**Questions I would ask**
1. Why is the warehouse being replaced: cost, capacity, lease or location?
2. Will both warehouses operate at the same time, and who pays for the overlap?
3. Does the remaining budget move to the new warehouse, or does it get a new one?
4. How long must the cost history be kept, and who needs access to it?

## Instructions for Candidates
Before starting the case study, read the [BRIEFING.md](BRIEFING.md) to quickly understand the domain, entities, business rules, and other relevant details.

**Analyze the Scenarios**: Carefully analyze each scenario and consider the tasks provided. To make informed decisions about the project's scope and ensure valuable outcomes, what key information would you seek to gather before defining the boundaries of the work? Your goal is to bridge technical aspects with business value, bringing a high level discussion; no need to deep dive.
