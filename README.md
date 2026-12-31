# Innovora WMS
### Warehouse Management System

Innovora WMS is a Java-based Warehouse Management System designed to manage warehouse operations, inventory movement, inbound shipments, purchase orders, and warehouse staff activities through a role-based web application.

The project focuses on reliable warehouse workflows, inventory accuracy, warehouse-level access control, and operational visibility.

## Project Objectives

- Manage warehouse inventory and stock movement.
- Organize inbound shipments, receiving, and putaway.
- Support purchase order and supplier management.
- Coordinate picking, packing, and dispatch operations.
- Track stock through cycle counts.
- Provide role-specific dashboards and operational reports.
- Maintain controlled access to warehouse operations.

## Technology Stack

| Component | Technology |
|---|---|
| Language | Java 17 |
| Backend | Java Servlets |
| Architecture | MVC |
| Frontend | JSP, HTML, CSS, JavaScript |
| Database | MySQL 8 |
| Build Tool | Apache Maven |
| Application Server | Apache Tomcat 9 |
| Database Connectivity | JDBC |
| Password Security | BCrypt |

## Core Modules

| Module | Description |
|---|---|
| Dashboard | Role-specific operational overview |
| Warehouse Locations | Warehouse and storage-location management |
| Purchase Orders | Purchase order creation and approval workflows |
| Suppliers | Supplier information management |
| Inbound Shipments | Shipment and inbound item tracking |
| Receiving | Inspection and recording of received goods |
| Putaway | Movement of accepted goods into warehouse storage |
| Inventory Control | Inventory visibility and stock management |
| Picking | Warehouse order-picking operations |
| Packing | Preparation of picked goods |
| Dispatch | Outbound shipment operations |
| Cycle Counts | Physical stock verification |
| Reports | Operational and inventory reporting |
| User Access | Role-based access management |
| Audit Logs | Operational activity tracking |

## Receiving and Putaway Workflow

The inbound workflow is designed around shipment-based receiving.

1. Purchase orders are created and managed through the purchase order module.
2. Inbound shipments contain the items expected at the warehouse.
3. Shipment items are inspected during receiving.
4. Accepted quantities are recorded against inventory and the corresponding purchase order lines.
5. Damaged quantities are recorded as receiving discrepancies.
6. Missing quantities remain outstanding.
7. Accepted goods proceed to putaway.
8. Putaway completion updates the operational workflow.

Purchase orders are not received directly through the purchase order screen. Inbound shipment processing is the receiving path.

## Role-Based Access Control

The application supports the following roles:

| Role | Responsibility |
|---|---|
| ADMIN | Global system administration and oversight |
| WAREHOUSE_MANAGER | Warehouse operations and management |
| PURCHASE_MANAGER | Purchase order and supplier-related management |
| INVENTORY_STAFF | Assigned warehouse operational tasks |
| VIEWER | Read-only access |

Access is controlled by role and, for non-administrator users, warehouse assignment.

The application enforces permissions on the backend rather than relying only on frontend visibility.

## Application Architecture

The project follows a Java Servlet/JSP MVC structure.

```text
src/
└── main/
    ├── java/
    │   └── com/inventory/
    │       ├── controller/
    │       ├── dao/
    │       ├── filter/
    │       ├── model/
    │       ├── service/
    │       └── util/
    │
    └── webapp/
        ├── WEB-INF/
        │   ├── views/
        │   └── web.xml
        ├── css/
        └── ...
```

### Architectural responsibilities

- **Controller:** Handles HTTP requests and coordinates application workflows.
- **DAO:** Handles database access and SQL operations.
- **Service:** Contains business logic and workflow rules.
- **Model:** Represents application entities and data.
- **Filter:** Supports request-level security and access control.
- **JSP:** Renders application views.

## Prerequisites

Install the following software:

- JDK 17
- Apache Maven 3.9+
- MySQL 8
- Apache Tomcat 9

## Database Configuration

1. Create the MySQL database named `inventory_warehouse`.
2. Configure a database user with the required permissions.
3. Review the SQL migration files in:

```text
database/migrations/
```

The project contains the following migration files:

```text
001_wms_schema_upgrade.sql
002_invora_core_enhancements.sql
003_wms_modernization.sql
```

Review the migration prerequisites and apply migrations in the appropriate order to the compatible database schema.

### Database connection

A configuration template is provided at:

```text
config/db.properties.example
```

Configure database connectivity using environment variables:

```text
DB_URL=jdbc:mysql://localhost:3306/inventory_warehouse
DB_USER=invora_app
DB_PASSWORD=your_secure_password
```

Alternatively, configure the supported JVM system properties:

```text
-Ddb.url=jdbc:mysql://localhost:3306/inventory_warehouse
-Ddb.user=invora_app
-Ddb.password=your_secure_password
```

**Security:** Never commit actual database credentials, production passwords, or private keys. Use environment variables or secure deployment configuration.

## Build the Project

From the project root, run:

```bash
mvn clean package
```

The generated WAR file is:

```text
target/inventory-warehouse.war
```

## Deploy to Apache Tomcat

1. Build the project using Maven.
2. Copy `target/inventory-warehouse.war` into the Tomcat `webapps` directory.
3. Configure the database environment variables for the Tomcat process.
4. Start or restart Tomcat.
5. Open the application in a browser.

Default local application URL:

```text
http://localhost:8080/inventory-warehouse/
```

## Security Considerations

The application includes security-related mechanisms such as:

- Role-based access control.
- Warehouse-level access restrictions.
- BCrypt password hashing.
- CSRF protection for applicable state-changing requests.
- Server-side validation and business-rule enforcement.
- Database credentials supplied through external configuration.
- Separation of controller, service, and database-access responsibilities.

## Build and Testing Status

The project has been successfully packaged using:

```bash
mvn clean package
```

The latest verified build completed successfully.

Automated test sources were not present in that build, so Maven reported:

```text
No tests to run.
```

A successful build confirms compilation and packaging; it does not, by itself, establish that every business workflow has been tested.

## Project Status

Innovora WMS is being developed as a final-year academic project with an emphasis on:

- Correct warehouse workflows.
- Reliable inventory data.
- Secure role-based access.
- Maintainable application architecture.
- Deployment and documentation.

## Future Enhancements

Potential future improvements include:

- Expanded automated testing.
- Enhanced operational analytics.
- Additional warehouse performance metrics.
- Further integration capabilities.

## Repository

GitHub: https://github.com/23A31A0517/innovora-wms
