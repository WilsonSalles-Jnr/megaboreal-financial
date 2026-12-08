# Financial API — Architecture, Security and Development Guidelines

**Repository:** `financial-api`
**Domain:** Financial Management
**Architecture:** Multi-Tenant SaaS / Whitelabel
**Language:** Java 21+
**Framework:** Spring Boot 4.x
**Database:** PostgreSQL
**Authentication:** Centralized Authentication API (Keycloak / OAuth 2.1 / OIDC)
**Document Version:** 1.0

---

# 1. Project Overview

## 1.1. Objective

The `financial-api` repository is responsible for centralizing all financial operations within the SaaS ecosystem.

Its primary objective is to provide a secure, scalable, consistent, and auditable financial management system that can be consumed by other APIs in the platform.

The Financial API must be the authoritative source of financial information, ensuring that all financial records follow standardized business rules, regardless of which application or API originated the operation.

The system must support multiple business segments through a Whitelabel architecture.

It must support both B2B and B2C scenarios, with strict tenant isolation and centralized authorization.

## 1.2. Main Responsibilities

The Financial API must provide:

- Accounts payable management.
- Accounts receivable management.
- Financial transactions and movements.
- Cash flow management.
- Financial accounts and bank accounts.
- Payment and receipt registration.
- Installment management.
- Financial categories and classifications.
- Document type registration.
- Cost centers.
- Revenue and expense classification.
- Financial reconciliation.
- Financial reports.
- DRE (Demonstration of Income Statement).
- Financial history and audit logs.
- Integration with other APIs.
- Financial events and notifications.
- Financial indicators and summaries.

## 1.3. Architectural Principle

The Financial API must be independent from the business APIs that consume it.

For example:

- Sales API can generate accounts receivable.
- Purchase API can generate accounts payable.
- Service Order API can generate financial obligations.
- Subscription API can generate recurring receivables.
- Authentication API provides identity and authorization.
- Financial API manages the resulting financial records.

Other APIs must never directly modify the Financial API database.

All financial operations must go through its public API or authorized internal integration mechanisms.

---

# 2. Technology Stack

The implementation must prioritize security, maintainability, transactional consistency, and long-term scalability.

| Technology | Responsibility |
|---|---|
| Java 21+ | Main programming language |
| Spring Boot 4.x | Application framework |
| Spring Security 7 | Security and authorization |
| Spring Data JPA | Persistence |
| Hibernate | ORM |
| PostgreSQL | Primary database |
| Liquibase | Database migrations |
| Spring Validation | Input validation |
| Nimbus JOSE + JWT | JWT validation when needed |
| Redis | Distributed caching and temporary coordination |
| Spring Actuator | Health checks and metrics |
| OpenTelemetry | Distributed tracing |
| Micrometer | Application metrics |
| Spring AMQP / Kafka integration | Asynchronous communication when required |
| Transactional Outbox | Reliable event publishing |
| Lombok | Boilerplate reduction |
| JUnit 5 | Unit and integration testing |
| Testcontainers | Infrastructure testing |

### Technology restrictions

- PostgreSQL must be the financial source of truth.
- Redis must never be used as the primary storage for financial balances or transactions.
- All database modifications must be versioned through Liquibase.
- Financial operations must use transactional boundaries.
- Avoid unnecessary dependencies.
- Prefer Java records for immutable DTOs where appropriate.
- Use Lombok to reduce boilerplate without compromising readability.
- Avoid exposing JPA entities through REST controllers.
- Avoid distributed transactions between microservices.

---

# 3. Integration with Authentication API

The Financial API must integrate with the centralized Authentication API already established in the SaaS ecosystem.

It must never implement its own user authentication mechanism.

The Authentication API is responsible for:

- User registration.
- User authentication.
- Identity management.
- Organization management.
- Matrix and branch relationships.
- Membership management.
- Plans and subscriptions.
- Roles and permissions.
- Token issuance.
- Session management.

The Financial API is responsible for enforcing authorization within its own financial domain.

## 3.1. Authentication Architecture

Use OAuth 2.1 / OpenID Connect with JWT access tokens.

The Financial API must validate access tokens using the Authentication API's JWKS endpoint.

Token validation must include:

- Signature verification.
- Expected issuer (`iss`).
- Expected audience (`aud`).
- Expiration (`exp`).
- Not-before (`nbf`), when present.
- Authorized scopes.
- Required tenant and organization context.
- Membership and authorization context.

The API must never trust an organization or tenant identifier supplied exclusively through frontend request parameters.

## 3.2. Expected JWT Claims

The Authentication API should provide claims similar to:

```json
{
  "iss": "https://auth.example.com",
  "aud": ["financial-api"],
  "sub": "user-uuid",
  "organization_id": "organization-uuid",
  "tenant_id": "tenant-uuid",
  "membership_id": "membership-uuid",
  "roles": [
    "FINANCIAL_MANAGER"
  ],
  "scope": "financial:read financial:write",
  "jti": "token-uuid",
  "iat": 1796500000,
  "exp": 1796503600
}
```

These claims are illustrative. The actual implementation must follow the centralized Authentication API contract.

### Important distinctions

- `sub`: Global user identity.
- `organization_id`: Organization or matrix that owns the financial operation.
- `tenant_id`: Tenant context used for data isolation.
- `membership_id`: User membership within the organization.
- `roles`: Authorization roles.
- `scope`: Permissions granted to the application or client.

A user may belong to multiple organizations and must only access financial information belonging to the organization in the active authorization context.

## 3.3. B2B Authorization

For B2B organizations:

- Financial data must belong to a specific organization.
- A matrix may have multiple branches.
- Branches must be associated with their owning organization.
- Users may have different permissions across organizations.
- Financial visibility must respect the user's membership and assigned permissions.
- Organization-level consolidated reports must only include authorized branches.

The API must support both consolidated matrix operations and branch-specific financial operations.

The organization must remain the owner of the financial data, even when a branch originates a transaction.

## 3.4. B2C Authorization

For B2C operations:

- A user may own an individual financial account.
- Personal financial records must remain isolated from organizational records.
- A B2C user must never access B2B financial information without explicit authorization.
- Ownership must be validated server-side.

Do not assume that every financial record belongs to a business organization.

Implement a clear ownership model that supports both individual and organizational contexts.

## 3.5. Service-to-Service Authentication

Other APIs must be able to communicate with Financial API without requiring a human user session.

Use OAuth 2.1 Client Credentials for machine-to-machine communication.

Examples:

- Sales API.
- Purchase API.
- Service Order API.
- Subscription API.
- Inventory API.

Each API must have its own client identity and explicitly authorized scopes.

Suggested scopes:

```text
financial:read
financial:write
financial:payables:write
financial:receivables:write
financial:transactions:write
financial:reports:read
financial:dre:read
financial:categories:read
```

A service account must not automatically receive administrative permissions.

When an API acts on behalf of an organization, the organization context must be validated against the authenticated client's authorized organizations or delegated permissions.

Never accept arbitrary organization identifiers just because a service is authenticated.

---

# 4. Multi-Tenant Data Isolation

Multi-tenancy is a critical requirement.

Financial information is highly sensitive and must never be exposed across organizations.

## 4.1. Mandatory Ownership Fields

Financial tables must contain the appropriate ownership fields.

For organizational financial records:

```text
organization_id
tenant_id
branch_id (nullable when applicable)
```

For individual financial records:

```text
owner_user_id
tenant_id (when applicable)
```

The implementation must define a consistent ownership strategy instead of allowing ambiguous combinations.

## 4.2. Isolation Requirements

- All financial queries must be tenant-scoped.
- All financial queries must validate organization ownership.
- Branch-level access must be validated.
- Cross-tenant queries must be prohibited.
- Tenant identifiers must come from validated security context.
- Repository methods must not expose unrestricted financial queries to business services.
- Background jobs must explicitly establish their tenant context.
- Asynchronous messages must carry validated tenant and organization identifiers.

## 4.3. PostgreSQL Row-Level Security

Use PostgreSQL Row-Level Security (RLS) as an additional security layer.

Example:

```sql
ALTER TABLE financial_account ENABLE ROW LEVEL SECURITY;

CREATE POLICY financial_account_tenant_policy
ON financial_account
USING (
    tenant_id = current_setting('app.tenant_id', true)::uuid
);
```

The application must establish the correct context inside each transaction:

```sql
SET LOCAL app.tenant_id = 'tenant-uuid';
```

Important implementation requirements:

- Use transaction-local settings.
- Never rely exclusively on application-side filters.
- Ensure the application database user cannot bypass RLS.
- Validate connection pooling behavior.
- Establish tenant context before accessing protected tables.
- Include integration tests for cross-tenant access attempts.

For organizational records, additional organization-level checks must also be implemented.

RLS is defense in depth, not a replacement for authorization in the application layer.

---

# 5. Financial Domain Architecture

The Financial API must distinguish between financial obligations, actual financial movements, and accounting classifications.

These concepts must not be mixed.

## 5.1. Accounts Payable

Represents financial obligations that the organization must pay.

Examples:

- Supplier invoices.
- Operational expenses.
- Employee-related payments.
- Rent.
- Utility bills.
- Taxes.
- Service subscriptions.

Suggested entity:

`FinancialPayable`

Fields:

```text
id
tenant_id
organization_id
branch_id
supplier_id
document_type_id
document_number
description
original_amount
remaining_amount
issue_date
competence_date
due_date
status
category_id
cost_center_id
created_by
created_at
updated_at
```

Possible statuses:

```text
DRAFT
PENDING
PARTIALLY_PAID
PAID
OVERDUE
CANCELLED
```

Requirements:

- Support installment generation.
- Support partial payments.
- Support multiple payments against one payable.
- Support due-date changes with audit history.
- Support attachments and document references.
- Support recurring expenses.
- Prevent duplicate financial registrations when integrated with other APIs.

## 5.2. Accounts Receivable

Represents financial amounts owed to the organization.

Examples:

- Product sales.
- Service orders.
- Customer invoices.
- Subscription payments.
- Contractual payments.
- Other commercial revenue.

Suggested entity:

`FinancialReceivable`

Fields:

```text
id
tenant_id
organization_id
branch_id
customer_id
document_type_id
document_number
description
original_amount
remaining_amount
issue_date
competence_date
due_date
status
category_id
cost_center_id
origin_type
origin_id
created_by
created_at
updated_at
```

Possible statuses:

```text
DRAFT
PENDING
PARTIALLY_RECEIVED
RECEIVED
OVERDUE
CANCELLED
```

Requirements:

- Support partial receipts.
- Support multiple installments.
- Support payment methods.
- Support discounts.
- Support interest and penalties.
- Support recurring receivables.
- Support reconciliation.
- Maintain complete payment history.

## 5.3. Installments

Installments must be independent financial records linked to their respective payable or receivable.

Suggested entity:

`FinancialInstallment`

Fields:

```text
id
tenant_id
organization_id
parent_type
parent_id
installment_number
amount
remaining_amount
issue_date
due_date
status
created_at
updated_at
```

Example:

A sale of R$ 1,500.00 divided into three installments:

| Installment | Amount | Due date |
|---|---:|---|
| 1 | R$ 500.00 | 10/01 |
| 2 | R$ 500.00 | 10/02 |
| 3 | R$ 500.00 | 10/03 |

Each installment must be independently payable or receivable.

The sum of installment amounts must equal the original obligation, subject to explicitly registered adjustments.

---

# 6. Financial Transactions

Financial transactions represent actual financial movements.

Examples:

- Payment of an invoice.
- Receipt from a customer.
- Bank transfer.
- Cash withdrawal.
- Bank deposit.
- Financial adjustment.
- Refund.
- Reversal.

Suggested entity:

`FinancialTransaction`

Fields:

```text
id
tenant_id
organization_id
branch_id
financial_account_id
transaction_type
amount
transaction_date
description
origin_type
origin_id
status
external_reference
idempotency_key
created_by
created_at
```

Possible transaction types:

```text
INCOME
EXPENSE
TRANSFER
ADJUSTMENT
REFUND
REVERSAL
```

Possible statuses:

```text
PENDING
CONFIRMED
REVERSED
CANCELLED
```

## 6.1. Transaction Rules

- Confirmed transactions must not be physically deleted.
- Financial corrections must use reversals or compensating entries.
- Every transaction must have an audit trail.
- A transaction must be associated with an authorized financial account.
- Amounts must use `BigDecimal` in Java.
- Use `NUMERIC(19,4)` or an appropriate precision for monetary storage.
- Never use floating-point types for monetary calculations.
- Currency must be explicit, preferably ISO 4217.
- Use UTC for timestamps and a consistent business timezone for date-based financial reporting.

## 6.2. Double-Entry Accounting

The financial core should be prepared for double-entry accounting.

Every confirmed accounting event must generate balanced debit and credit entries.

Example:

A customer pays R$ 500.00.

```text
DEBIT:
Cash/Bank Account       R$ 500.00

CREDIT:
Accounts Receivable     R$ 500.00
```

A supplier invoice is paid:

```text
DEBIT:
Accounts Payable        R$ 500.00

CREDIT:
Cash/Bank Account       R$ 500.00
```

The sum of debits must always equal the sum of credits within the same accounting transaction and currency.

Implement:

- `AccountingEntry`
- `AccountingEntryLine`
- `ChartOfAccounts`
- `AccountingPeriod`

Accounting entries must be immutable after posting.

Corrections must generate reversal entries and new accounting entries.

The system must not confuse cash movement with accounting recognition.

For example, an invoice may affect the DRE in its competence period, while its payment occurs in a different month.

---

# 7. Financial Accounts

The API must support multiple financial accounts per organization.

Examples:

- Cash register.
- Bank account.
- Digital wallet.
- Payment processor.
- Petty cash.
- Investment account, when applicable.

Suggested entity:

`FinancialAccount`

Fields:

```text
id
tenant_id
organization_id
branch_id
name
account_type
bank_code
agency
account_number
currency
initial_balance
status
created_at
updated_at
```

Possible account types:

```text
CASH
BANK
DIGITAL_WALLET
PAYMENT_PROCESSOR
OTHER
```

Account balances must be derived from confirmed financial movements or accounting entries.

A cached balance may be maintained for performance, but it must be reconcilable against the immutable transaction history.

Transfers between accounts must create linked outgoing and incoming movements.

A transfer must not be treated as revenue or expense.

---

# 8. Financial Categories

Financial categories organize income and expenses.

Examples:

```text
INCOME
  - Product Sales
  - Service Revenue
  - Subscription Revenue
  - Other Revenue

EXPENSE
  - Rent
  - Electricity
  - Water
  - Payroll
  - Taxes
  - Suppliers
  - Marketing
  - Infrastructure
```

Suggested entity:

`FinancialCategory`

Fields:

```text
id
tenant_id
organization_id
parent_id
name
description
category_type
accounting_classification
active
created_at
updated_at
```

Category types:

```text
INCOME
EXPENSE
ASSET
LIABILITY
EQUITY
```

Requirements:

- Support hierarchical categories.
- Support organization-specific categories.
- Support standard system categories.
- Prevent incompatible category types.
- Preserve historical classification when a category is modified.
- Allow categories to be associated with accounting accounts.

System categories must not be freely modified by individual tenants.

---

# 9. Document Types and DRE Classification

This is a fundamental part of the Financial API.

The system must allow organizations to register and configure document types used to classify financial events and generate management reports.

Examples:

- Sales invoice.
- Service invoice.
- Supplier invoice.
- Utility bill.
- Payroll document.
- Tax document.
- Credit note.
- Debit note.
- Refund document.
- Bank statement.
- Internal financial adjustment.

Suggested entity:

`FinancialDocumentType`

Fields:

```text
id
tenant_id
organization_id
code
name
description
document_category
financial_nature
dre_classification_id
default_category_id
default_cost_center_id
requires_attachment
active
created_at
updated_at
```

The document type must be configurable according to the organization's business requirements.

## 9.1. DRE Classification

Do not hardcode the DRE structure directly into the application.

Create a configurable classification structure.

Suggested entity:

`DreClassification`

Fields:

```text
id
tenant_id
organization_id
parent_id
code
name
description
classification_type
display_order
active
created_at
updated_at
```

Possible classifications:

```text
GROSS_REVENUE
SALES_DEDUCTIONS
NET_REVENUE
COST_OF_GOODS_SOLD
GROSS_PROFIT
OPERATING_EXPENSES
FINANCIAL_REVENUE
FINANCIAL_EXPENSES
TAXES
NET_INCOME
```

The classification hierarchy must support different reporting structures.

Example:

```text
REVENUE
  1. Gross Revenue
     1.1 Product Sales
     1.2 Service Revenue

  2. Sales Deductions
     2.1 Taxes on Sales
     2.2 Sales Returns

  3. Net Revenue

COSTS
  4. Cost of Goods Sold
  5. Direct Service Costs

OPERATING EXPENSES
  6. Administrative Expenses
  7. Commercial Expenses
  8. Personnel Expenses

FINANCIAL RESULT
  9. Financial Revenue
  10. Financial Expenses

RESULT
  11. Net Income
```

This is an illustrative management structure, not a universal statutory accounting template.

## 9.2. DRE Rules

The DRE must support at least two reporting perspectives:

**Accrual basis (competence):**

Recognizes revenue and expenses in the period in which they are economically earned or incurred.

**Cash basis:**

Reports actual cash receipts and payments in the period in which money moves.

The system must never mix these two perspectives without explicitly identifying the selected basis.

For accrual-based reporting, financial recognition must be represented independently from settlement.

For cash-based reporting, only confirmed financial movements should be included.

The DRE engine must support:

- Monthly DRE.
- Quarterly DRE.
- Annual DRE.
- Custom date ranges.
- Consolidated organization DRE.
- Branch-specific DRE.
- Comparative periods.
- Revenue and expense breakdowns.
- Category-level analysis.
- Cost center analysis.
- Export to PDF, CSV and XLSX.

DRE calculations must be based on posted accounting events and their classifications, not merely on the current status of payables and receivables.

For statutory accounting requirements, the system must allow integration with an accounting specialist or external accounting software.

---

# 10. Cost Centers

The Financial API must support cost center management.

Examples:

- Administration.
- Sales.
- Marketing.
- Operations.
- Customer Support.
- Technology.
- Branch-specific departments.

Suggested entity:

`CostCenter`

Fields:

```text
id
tenant_id
organization_id
parent_id
code
name
description
active
created_at
updated_at
```

Financial records must optionally reference a cost center.

Cost centers must enable:

- Expense allocation.
- Revenue allocation.
- Departmental reporting.
- Profitability analysis.
- Branch-level financial reports.

The architecture should support allocation of a single financial record across multiple cost centers.

---

# 11. Payment and Receipt Management

Implement a dedicated settlement mechanism.

Suggested entities:

- `FinancialSettlement`
- `FinancialSettlementAllocation`
- `FinancialPaymentMethod`

A settlement represents an actual payment or receipt and may allocate its amount across one or more financial installments.

The system must support:

- Cash.
- Bank transfer.
- PIX.
- Credit card.
- Debit card.
- Payment slip.
- Other configurable payment methods.

Payment methods must not be hardcoded into business logic.

## 11.1. Partial Payments

Example:

A payable of R$ 1,000.00 receives a payment of R$ 400.00.

Expected result:

```text
Original amount:      R$ 1,000.00
Paid amount:          R$   400.00
Remaining amount:     R$   600.00
Status:               PARTIALLY_PAID
```

A subsequent payment of R$ 600.00 changes its status to `PAID`.

All settlement allocations must be recorded independently.

## 11.2. Reversals

If a payment is incorrectly registered, the system must not delete the original payment.

Instead:

1. Register a reversal.
2. Reference the original settlement.
3. Reverse its accounting effects.
4. Recalculate the installment's outstanding balance.
5. Preserve the complete audit history.

---

# 12. Integration with Other APIs

The Financial API must expose a stable integration contract.

Other APIs must be able to create financial records without directly manipulating the internal financial database.

## 12.1. Origin Tracking

Every externally generated financial record must identify its source.

Example:

```json
{
  "origin": {
    "service": "sales-api",
    "entity": "SALE",
    "entityId": "sale-uuid"
  }
}
```

Persist:

```text
origin_service
origin_type
origin_id
```

The combination must support duplicate prevention and traceability.

## 12.2. Example: Sales API Integration

When a sale is completed:

```text
Sales API
    |
    | Sale completed
    |
    v
Financial API
    |
    | Create receivable
    |
    v
FinancialReceivable
    |
    | Generate installments
    |
    v
FinancialInstallment
```

The Sales API must not create financial transactions directly.

When the customer makes a payment:

```text
Payment API / Sales API
    |
    | Payment confirmation
    |
    v
Financial API
    |
    | Register settlement
    |
    v
FinancialTransaction
    |
    v
AccountingEntry
```

## 12.3. API Integration Requirements

- Authenticate every service request.
- Validate client permissions.
- Validate organization context.
- Validate origin identifiers.
- Use idempotency keys.
- Use request correlation IDs.
- Record the originating service.
- Return stable resource identifiers.
- Publish integration events after successful database commits.

## 12.4. Idempotency

Financial operations must be idempotent whenever they can be retried.

Especially:

- Creating payables.
- Creating receivables.
- Registering payments.
- Registering receipts.
- Confirming transactions.
- Reversing settlements.

Use an `Idempotency-Key` HTTP header.

Persist the key with its organization, operation, request fingerprint and resulting resource.

Repeated requests with the same key and equivalent payload must return the original result instead of generating duplicate financial records.

A reused key with a different payload must return a conflict.

---

# 13. Event-Driven Architecture

The Financial API should support asynchronous communication with other services.

Use the Transactional Outbox pattern to guarantee reliable event publication.

Events must only be published after their corresponding database transaction commits.

Suggested events:

```text
financial.payable.created
financial.payable.updated
financial.payable.paid
financial.payable.overdue

financial.receivable.created
financial.receivable.updated
financial.receivable.received
financial.receivable.overdue

financial.transaction.created
financial.transaction.confirmed
financial.transaction.reversed

financial.settlement.created
financial.settlement.reversed

financial.account.balance.updated

financial.dre.generated
```

Each event should include:

```json
{
  "eventId": "event-uuid",
  "eventType": "financial.receivable.created",
  "occurredAt": "2026-12-08T10:00:00Z",
  "tenantId": "tenant-uuid",
  "organizationId": "organization-uuid",
  "branchId": "branch-uuid",
  "originService": "sales-api",
  "aggregateId": "receivable-uuid",
  "version": 1,
  "data": {}
}
```

Security requirements:

- Do not publish access tokens.
- Do not publish unnecessary personal information.
- Validate event origin.
- Support event deduplication.
- Support retries and dead-letter queues.
- Maintain event ordering where financial consistency requires it.

Consumers must be idempotent.

The initial implementation may use synchronous REST integration, with the Outbox infrastructure prepared for asynchronous messaging.

---

# 14. REST API Structure

Use RESTful conventions and versioned endpoints.

Base URL:

```text
/api/v1
```

## 14.1. Accounts Payable

```http
POST   /api/v1/payables
GET    /api/v1/payables
GET    /api/v1/payables/{id}
PUT    /api/v1/payables/{id}
POST   /api/v1/payables/{id}/installments
POST   /api/v1/payables/{id}/settlements
POST   /api/v1/payables/{id}/cancel
```

## 14.2. Accounts Receivable

```http
POST   /api/v1/receivables
GET    /api/v1/receivables
GET    /api/v1/receivables/{id}
PUT    /api/v1/receivables/{id}
POST   /api/v1/receivables/{id}/installments
POST   /api/v1/receivables/{id}/settlements
POST   /api/v1/receivables/{id}/cancel
```

## 14.3. Transactions

```http
POST   /api/v1/transactions
GET    /api/v1/transactions
GET    /api/v1/transactions/{id}
POST   /api/v1/transactions/{id}/confirm
POST   /api/v1/transactions/{id}/reverse
```

## 14.4. Financial Accounts

```http
POST   /api/v1/accounts
GET    /api/v1/accounts
GET    /api/v1/accounts/{id}
PUT    /api/v1/accounts/{id}
GET    /api/v1/accounts/{id}/balance
GET    /api/v1/accounts/{id}/statement
POST   /api/v1/accounts/transfers
```

## 14.5. Categories

```http
POST   /api/v1/categories
GET    /api/v1/categories
GET    /api/v1/categories/{id}
PUT    /api/v1/categories/{id}
DELETE /api/v1/categories/{id}
```

Deletion must be prohibited when a category is already referenced by financial history. Use deactivation instead.

## 14.6. Document Types

```http
POST   /api/v1/document-types
GET    /api/v1/document-types
GET    /api/v1/document-types/{id}
PUT    /api/v1/document-types/{id}
PATCH  /api/v1/document-types/{id}/status
```

## 14.7. DRE

```http
GET    /api/v1/dre
GET    /api/v1/dre/monthly
GET    /api/v1/dre/annual
GET    /api/v1/dre/comparative
GET    /api/v1/dre/export
```

Query parameters should support:

```text
startDate
endDate
basis
branchId
costCenterId
comparisonPeriod
```

Where `basis` is:

```text
ACCRUAL
CASH
```

## 14.8. Cost Centers

```http
POST   /api/v1/cost-centers
GET    /api/v1/cost-centers
GET    /api/v1/cost-centers/{id}
PUT    /api/v1/cost-centers/{id}
DELETE /api/v1/cost-centers/{id}
```

## 14.9. Reports

```http
GET    /api/v1/reports/cash-flow
GET    /api/v1/reports/accounts-payable
GET    /api/v1/reports/accounts-receivable
GET    /api/v1/reports/overdue
GET    /api/v1/reports/financial-summary
GET    /api/v1/reports/cost-centers
```

All list endpoints must support pagination, filtering and sorting.

---

# 15. Database Architecture

Use PostgreSQL as the primary persistence layer.

Organize the database into logical domains.

Suggested tables:

### Identity and Ownership

```text
financial_tenant_context
```

This table must only contain the minimum references needed by Financial API. Do not duplicate the authentication database.

### Financial Core

```text
financial_account
financial_transaction
financial_settlement
financial_settlement_allocation
financial_installment
```

### Payables and Receivables

```text
financial_payable
financial_receivable
```

### Classification

```text
financial_category
financial_document_type
financial_cost_center
financial_dre_classification
```

### Accounting

```text
financial_chart_of_accounts
financial_accounting_entry
financial_accounting_entry_line
financial_accounting_period
```

### Integration

```text
financial_idempotency
financial_outbox
financial_integration_reference
```

### Auditing

```text
financial_audit_log
```

Use UUID identifiers for externally exposed resources.

Use foreign keys and database constraints to guarantee referential integrity.

Important indexes:

```text
(tenant_id, organization_id)
(tenant_id, organization_id, due_date)
(tenant_id, organization_id, status)
(tenant_id, organization_id, transaction_date)
(tenant_id, organization_id, category_id)
(origin_service, origin_type, origin_id)
```

The actual index strategy must be validated against real query patterns.

---

# 16. Security Requirements

Financial data must receive a high level of protection.

## 16.1. Mandatory Controls

- JWT signature validation.
- OAuth 2.1 Client Credentials for service integrations.
- Strict audience validation.
- RBAC and ABAC authorization.
- Multi-tenant isolation.
- PostgreSQL RLS.
- Rate limiting.
- Input validation.
- SQL injection protection.
- Secure CORS configuration.
- TLS for all external communication.
- Secure secret management.
- Audit logging.
- Sensitive data protection.
- Protection against replay and duplicate financial requests.

## 16.2. Authorization Roles

Suggested roles:

```text
FINANCIAL_ADMIN
FINANCIAL_MANAGER
FINANCIAL_ANALYST
FINANCIAL_OPERATOR
FINANCIAL_VIEWER
ACCOUNTS_PAYABLE_MANAGER
ACCOUNTS_RECEIVABLE_MANAGER
FINANCIAL_AUDITOR
```

Permissions must be granular.

Example:

| Permission | Admin | Manager | Analyst | Operator | Viewer |
|---|---|---|---|---|---|
| View financial data | Yes | Yes | Yes | Yes | Yes |
| Create payable | Yes | Yes | No | Yes | No |
| Create receivable | Yes | Yes | No | Yes | No |
| Register settlement | Yes | Yes | No | Yes | No |
| Reverse transaction | Yes | Restricted | No | No | No |
| Generate DRE | Yes | Yes | Yes | No | No |
| Manage categories | Yes | Yes | No | No | No |

The final permission model must be configurable and enforced through the Authentication API's authorization contracts.

## 16.3. Audit

Record:

- User or service responsible.
- Organization.
- Tenant.
- Operation.
- Resource.
- Previous state when appropriate.
- New state when appropriate.
- Timestamp.
- Request correlation ID.
- Origin service.
- IP address when available and appropriate.

Audit records must not be modifiable through ordinary business endpoints.

Never log passwords, access tokens, secrets, or unnecessary sensitive financial data.

---

# 17. Business Consistency and Concurrency

Financial consistency is more important than maximizing write throughput.

All operations that modify financial balances must use appropriate transactional boundaries.

Requirements:

- Use database transactions.
- Use optimistic locking with `@Version` where appropriate.
- Use pessimistic locking for operations that require serialized balance updates.
- Prevent negative balances when the account configuration prohibits them.
- Validate available balances inside the transaction.
- Prevent concurrent settlement overpayment.
- Ensure debit and credit entries are balanced.
- Prevent duplicate settlements.
- Use database constraints where possible.

Example:

```java
@Transactional
public FinancialSettlement settleInstallment(
        UUID installmentId,
        BigDecimal amount
) {
    // Validate tenant and organization context.
    // Lock installment when required.
    // Validate outstanding balance.
    // Register settlement.
    // Generate financial transaction.
    // Generate accounting entries.
    // Update installment status.
    // Register outbox event.

    return settlement;
}
```

This example represents the required transactional workflow, not a complete implementation.

Do not split a financial settlement into independent database transactions that can leave partial financial state.

---

# 18. Financial Reports and Performance

Reports must be designed for potentially large financial datasets.

Requirements:

- Use optimized SQL for aggregation.
- Avoid loading entire financial histories into memory.
- Avoid N+1 queries.
- Use projections for reporting.
- Use appropriate database indexes.
- Support pagination where appropriate.
- Use asynchronous report generation for large exports.
- Cache only safe, tenant-scoped report results.
- Define cache invalidation rules.

Financial reports must always identify their reporting period, currency, organization, and calculation basis.

For DRE and historical reports, preserve the classification and accounting context used at the time of posting.

---

# 19. Observability and Monitoring

Implement Spring Actuator, Micrometer and OpenTelemetry.

Expose metrics such as:

```text
financial_payables_created_total
financial_receivables_created_total
financial_transactions_confirmed_total
financial_settlements_created_total
financial_settlements_reversed_total
financial_outbox_pending_total
financial_api_request_duration
financial_api_errors_total
```

Monitor:

- API availability.
- Database latency.
- Query performance.
- Failed financial operations.
- Outbox backlog.
- Event publishing failures.
- Authentication failures.
- Tenant isolation violations.
- Idempotency conflicts.

Use structured logs with correlation IDs.

Never expose tenant-sensitive information in public monitoring endpoints.

---

# 20. Suggested Package Structure

Organize the project by business domain rather than creating large generic service and controller packages.

```text
com.whitelabel.financial
│
├── FinancialApplication.java
│
├── config
│   ├── SecurityConfig.java
│   ├── OpenApiConfig.java
│   ├── DatabaseConfig.java
│   ├── RedisConfig.java
│   └── ObservabilityConfig.java
│
├── security
│   ├── JwtAuthenticationConverter.java
│   ├── TenantContext.java
│   ├── OrganizationContext.java
│   ├── CurrentUser.java
│   └── AuthorizationService.java
│
├── payable
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
│
├── receivable
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
│
├── transaction
│
├── settlement
│
├── account
│
├── installment
│
├── category
│
├── documenttype
│
├── dre
│
├── accounting
│
├── costcenter
│
├── report
│
├── integration
│   ├── client
│   ├── event
│   ├── outbox
│   └── idempotency
│
├── audit
│
└── shared
    ├── exception
    ├── response
    ├── validation
    ├── pagination
    └── util
```

Use clear domain boundaries and avoid unnecessary coupling between modules.

---

# 21. Testing Strategy

Financial correctness must be verified through automated tests.

## Unit Tests

Test:

- Payable calculations.
- Receivable calculations.
- Installment generation.
- Partial settlements.
- Interest and penalties.
- Discounts.
- Reversals.
- DRE calculations.
- Category validation.
- Authorization rules.

## Integration Tests

Use Testcontainers with PostgreSQL.

Test:

- Database constraints.
- Liquibase migrations.
- Transaction rollback.
- Concurrent settlements.
- Idempotency.
- RLS.
- Tenant isolation.
- JWT validation.
- Accounting entry consistency.
- Outbox publication.

## Security Tests

Mandatory scenarios:

1. User from organization A cannot access organization B.
2. User from tenant A cannot access tenant B.
3. B2C user cannot access B2B records.
4. Branch user cannot access unauthorized branches.
5. Service account cannot perform operations outside its scopes.
6. Expired JWT is rejected.
7. Invalid JWT signature is rejected.
8. Invalid audience is rejected.
9. Missing organization context is rejected when required.
10. Repeated settlement requests do not generate duplicate transactions.

## Financial Invariants

The following conditions must always hold:

- Settled amounts cannot exceed authorized outstanding amounts.
- A reversed settlement must have a corresponding reversal record.
- Posted accounting entries must balance.
- Transfers must not generate revenue or expenses.
- Confirmed transactions cannot be deleted.
- Financial balances must be reconcilable against their transaction history.
- Every financial record must have a valid ownership context.

---

# 22. Development Phases

Implementation must be incremental.

Do not attempt to implement the entire financial ecosystem in a single development phase.

## Phase 1 — Foundation and Security

- Spring Boot project.
- PostgreSQL configuration.
- Liquibase.
- Centralized Authentication API integration.
- JWT validation.
- Tenant context.
- Organization context.
- RLS.
- Global exception handling.
- Audit infrastructure.
- Integration testing.

## Phase 2 — Financial Core

- Financial accounts.
- Financial categories.
- Document types.
- Cost centers.
- Transactions.
- Financial history.
- Idempotency.

## Phase 3 — Payables and Receivables

- Accounts payable.
- Accounts receivable.
- Installments.
- Partial payments.
- Partial receipts.
- Settlement management.
- Reversals.

## Phase 4 — Accounting Engine

- Chart of accounts.
- Accounting entries.
- Double-entry bookkeeping.
- Accounting periods.
- Competence-based recognition.
- Reversal accounting.

## Phase 5 — DRE and Reports

- DRE classification.
- Accrual DRE.
- Cash-based reports.
- Monthly and annual reports.
- Comparative reports.
- Cost center reports.
- Export functionality.

## Phase 6 — Integrations

- Sales API integration.
- Purchase API integration.
- Service Order API integration.
- Subscription API integration.
- Transactional Outbox.
- Event consumers.
- Retry and dead-letter mechanisms.

## Phase 7 — Optimization

- Redis caching.
- Query optimization.
- Asynchronous reports.
- Performance tests.
- Monitoring dashboards.
- Production hardening.

---

# 23. Mandatory Development Rules for the AI Agent

The AI coding agent must follow these rules throughout implementation.

1. Always inspect the existing repository before creating or modifying files.
2. Preserve the established architecture and naming conventions.
3. Never implement a second authentication system.
4. Never duplicate the Authentication API database.
5. Never trust organization or tenant identifiers supplied exclusively by clients.
6. Never allow cross-tenant financial queries.
7. Never use `double` or `float` for financial values.
8. Never physically delete confirmed financial transactions.
9. Never modify posted accounting entries.
10. Always use reversals for financial corrections.
11. Always implement idempotency for externally retried financial operations.
12. Always use transactional boundaries for financial settlements.
13. Always preserve the originating API and external reference.
14. Always implement audit logging for financial mutations.
15. Always create Liquibase migrations for database changes.
16. Always implement unit and integration tests.
17. Never expose JPA entities through REST endpoints.
18. Never place business logic inside controllers.
19. Never publish integration events before the database transaction commits.
20. Never calculate DRE using only the current status of payables and receivables.
21. Always distinguish cash-basis and accrual-basis reports.
22. Always validate service-to-service permissions.
23. Never assume that a user has the same permissions across different organizations.
24. Never implement a feature that compromises financial consistency for performance.
25. Document relevant architectural decisions.

When requirements are ambiguous, the agent must analyze the financial and accounting implications before implementing the feature.

The agent must not invent accounting rules or silently change financial business behavior.

---

# 24. Definition of Done

A feature is only considered complete when:

- Business rules are implemented.
- Authorization is enforced.
- Tenant isolation is verified.
- Database migrations are created.
- Audit requirements are satisfied.
- Idempotency is implemented where applicable.
- Unit tests are passing.
- Integration tests are passing.
- Financial consistency is preserved.
- API documentation is updated.
- Error handling is standardized.
- Observability is implemented where necessary.

---

# 25. Final Architectural Principles

The Financial API must follow these principles:

**1. Financial data ownership**

Financial records belong to their respective organization or individual owner, never to the API that originated them.

**2. Centralized identity**

Authentication and identity management belong exclusively to the Authentication API.

**3. Independent authorization**

Financial API must independently enforce permissions for all financial operations.

**4. Immutable financial history**

Confirmed financial operations must preserve their historical integrity.

**5. Accounting consistency**

All accounting entries must be balanced and traceable.

**6. Multi-tenant isolation**

No organization, branch, or individual must access financial data outside their authorized context.

**7. Integration independence**

Business APIs must communicate through stable contracts without direct database access.

**8. Auditable operations**

Every financial mutation must be attributable to a user or authorized service.

**9. Scalability**

The system must support multiple organizations, branches, users, and business segments without compromising data isolation.

**10. Extensibility**

The architecture must allow future implementation of bank integrations, payment gateways, automatic reconciliation, tax integrations, and advanced financial analytics.

---

**Final objective:** Build a centralized, secure, auditable, multi-tenant Financial API that acts as the financial backbone of the Whitelabel SaaS ecosystem, allowing all other business APIs to generate and consume financial information through a consistent and controlled interface.