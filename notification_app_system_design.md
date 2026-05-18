# Stage 1

## Notification System REST API Design

### Base URL

```http
/api/v1
```

---

## Authentication Header

```http
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
```

---

# 1. Get All Notifications

## Endpoint

```http
GET /api/v1/notifications
```

## Query Parameters

```txt
?page=1&limit=20&type=Placement
```

## Response

```json
{
  "notifications": [
    {
      "id": "n101",
      "type": "Placement",
      "message": "Google is hiring for SDE roles",
      "isRead": false,
      "createdAt": "2026-05-18T10:00:00Z"
    }
  ],
  "page": 1,
  "limit": 20,
  "total": 100
}
```

---

# 2. Create Notification

## Endpoint

```http
POST /api/v1/notifications
```

## Request Body

```json
{
  "type": "Event",
  "message": "Hackathon starts tomorrow",
  "studentIds": [101, 102, 103]
}
```

## Response

```json
{
  "message": "Notification created successfully"
}
```

---

# 3. Mark Notification as Read

## Endpoint

```http
PATCH /api/v1/notifications/:id/read
```

## Response

```json
{
  "message": "Notification marked as read"
}
```

---

# 4. Delete Notification

## Endpoint

```http
DELETE /api/v1/notifications/:id
```

## Response

```json
{
  "message": "Notification deleted successfully"
}
```

---

# 5. Get Unread Notifications

## Endpoint

```http
GET /api/v1/notifications/unread
```

## Response

```json
{
  "count": 5,
  "notifications": []
}
```

---

# Real-Time Notification Mechanism

The system will use WebSockets with Socket.IO for real-time notification delivery.

## Workflow

1. User logs in
2. Client establishes WebSocket connection
3. Server pushes notifications instantly
4. Notifications appear without refreshing the page

## Advantages

- Real-time updates
- Reduced polling
- Better user experience
- Lower API load


# Stage 2

## Database Choice

I would use PostgreSQL as the primary database for the notification system.

### Reason

- It has structured relational data
- It follows ACID
- It has strong indexing
- Transactions are proper
- It has better query optimization than mysql
- It is scalable

---

# Database Schema Design

## students Table

```sql
CREATE TABLE students (
    id UUID PRIMARY KEY,
    name VARCHAR(100),
    email VARCHAR(100) UNIQUE,
    createdAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

## notifications Table

```sql
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    studentId UUID REFERENCES students(id),
    notificationType VARCHAR(20),
    message TEXT,
    isRead BOOLEAN DEFAULT false,
    createdAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

# Explanation of Fields

## students Table

| Column | Description |
|---|---|
| id | Unique student ID |
| name | Student name |
| email | Student email |
| createdAt | Account creation time |

---

## notifications Table

| Column | Description |
|---|---|
| id | Unique notification ID |
| studentId | Reference to student |
| notificationType | Type of notification |
| message | Notification message |
| isRead | Read/unread status |
| createdAt | Notification creation time |

---

# Relationships

- One student many notification
- studentId is a foreign key


---

# Example Queries

## Fetch Notifications for Student

```sql
SELECT *
FROM notifications
WHERE studentId = '101'
ORDER BY createdAt DESC
LIMIT 20;
```

---

## Mark Notification as Read

```sql
UPDATE notifications
SET isRead = true
WHERE id = 'n101';
```

---

## Delete Notification

```sql
DELETE FROM notifications
WHERE id = 'n101';
```

---

# Potential Scaling Problems

As the system grows to millions of notifications:

- Notifications table becomes very large
- Query response time increases
- Sorting operations become slower
- High read traffic overloads DB
- Frequent writes increase load

---

# Solutions to Scaling Problems

## 1. Indexing

Create indexes on frequently queried columns.

### Example

```sql
CREATE INDEX idx_student_notifications
ON notifications(studentId, createdAt DESC);
```

---

## 2. Pagination

Fetch notifications in small batches.

### Example

```sql
LIMIT 20 OFFSET 0;
```

---

## 3. Redis Caching

Store recent notifications in Redis for faster retrieval.

### Benefits

- Reduced DB load
- Faster response times

---

## 4. Database Partitioning

Partition notifications table by date.

### Benefits

- Faster queries
- Easier maintenance

---

## 5. Read Replicas

Use separate read databases for scaling read operations.

### Benefits

- Better scalability
- Reduced primary DB load

---

# Why PostgreSQL Instead of MongoDB?

PostgreSQL is preferred because:

- Relationships are important
- Notifications require structured queries
- Better transaction support
- Strong consistency guarantees
- Better performance for relational data


# Stage 3


Yes, the query is functionally correct because it fetches all unread notifications of a particular student and sorts them by newest first.

```sql
SELECT * FROM notifications
WHERE studentID = 1042 AND isRead = false
ORDER BY createdAt DESC;
```

However,the query is logically correct, it becomes slow when the database grows very large.

---

## Slow Query

The database currently contains:

- 50,000 students
- 5,000,000 notifications

Without proper indexing, the database performs a full table scan.

This means:

1. The database checks every row in the `notifications` table.
2. It filters rows matching:
   - `studentID = 1042`
   - `isRead = false`
3. It then sorts the results using `ORDER BY createdAt DESC`.

For millions of rows, this operation becomes expensive in terms of:

- CPU usage
- Disk I/O
- Sorting time
- Memory consumption

### Likely Time Complexity

Without indexes:

```text
O(N)
```

Where `N` is the total number of notifications.

Sorting may additionally require:

```text
O(N log N)
```

for large datasets.

---

## Changes

Instead of scanning the whole table, I would create a composite index.

### Recommended Index

```sql
CREATE INDEX idx_notifications_student_read_created
ON notifications(studentID, isRead, createdAt DESC);
```

### Why This Helps

This index allows the database to:

1. Quickly locate rows for a specific `studentID`
2. Filter unread notifications using `isRead`
3. Return rows already sorted by `createdAt DESC`

This avoids:

- full table scans
- unnecessary sorting operations

### Improved Performance

With indexing, lookup complexity becomes approximately:

```text
O(log N)
```

which is significantly faster than scanning millions of rows.

---

## Should We Add Indexes on Every Column?

No, adding indexes on every column is not a good idea.

Although indexes improve read speed, too many indexes create several problems.

### 1. Increased Storage Usage

Each index consumes extra disk space.

### 2. Slower INSERT, UPDATE, DELETE Operations

Whenever data changes, all related indexes must also be updated.

### 3. Poor Query Planner Decisions

Too many indexes may confuse the query optimizer and reduce efficiency.

### 4. Maintenance Overhead

Indexes require maintenance and increase database complexity.

---

## Query to Find Students Who Got Placement Notifications in the Last 7 Days

```sql
SELECT DISTINCT studentID
FROM notifications
WHERE notificationType = 'Placement'
AND createdAt >= NOW() - INTERVAL '7 days';
```

### Explanation

This query:

1. Filters only placement notifications
2. Checks notifications created within the last 7 days
3. Uses `DISTINCT` to avoid duplicate student IDs

---

## Additional Optimization Suggestions

If notification data continues growing rapidly, additional optimizations can be used:

- pagination using `LIMIT` and `OFFSET`
- table partitioning by date
- archiving old notifications
- caching frequently accessed notifications

These techniques help maintain good performance at scale.

# Stage 4

# Solutions to Improve Performance of database

## 1. Implement Caching

### Solution

Store frequently accessed notifications in a cache system such as Redis instead of querying the database every time.

### Flow

1. User requests notifications
2. Application first checks Redis cache
3. If data exists:
   - return cached data
4. Otherwise:
   - fetch from database
   - store in Redis
   - return response


### Advantages

- extremely fast response time
- reduces database load significantly
- improves scalability
- better user experience

### Tradeoffs

- extra infrastructure required
- cache invalidation becomes challenging


---

## 2. Use Pagination

### Solution

Instead of fetching all notifications, fetch only a limited number.

### Example Query

```sql
SELECT *
FROM notifications
WHERE studentID = 1042
ORDER BY createdAt DESC
LIMIT 20 OFFSET 0;
```

### Advantages

- reduces amount of data transferred
- decreases query execution time
- lowers memory usage
- faster page loading

### Tradeoffs

- additional frontend handling required
- users must load more pages for older notifications

---

## 3. Lazy Loading / Infinite Scrolling

### Solution

Load notifications only when the user scrolls down instead of loading everything initially.

### Advantages

- faster initial page load
- lower server load
- improved user experience

### Tradeoffs

- more frontend complexity
- requires asynchronous API handling

---

## 4. Use WebSockets for Real-Time Notifications

### Solution

Push notifications to users only when new notifications arrive instead of repeatedly requesting data.

### Advantages

- real-time updates
- fewer repeated database queries
- better user experience

### Tradeoffs

- harder implementation
- persistent connections consume server resources
- scaling WebSockets requires additional planning

---

# Stage 5

# Problems in the Current Implementation

The current implementation processes notifications sequentially:

```text
send_email → save_to_db → push_to_app
```

for every student one by one.

For 50,000 students, this approach has several major problems.

---

## Shortcomings of the Current Design

### 1. Very Slow Processing

The system sends notifications sequentially.

This means:

- email API call waits for completion
- database insert waits
- app push waits
- then only the next student is processed

For 50,000 students, this may take several minutes or even hours.

---

### 2. Single Failure Stops Reliability

If `send_email()` fails midway for some students:

- some students receive notifications
- others do not
- system becomes inconsistent

Example:

```text
20,000 students notified successfully
200 email failures
remaining students may or may not be processed
```

This creates partial delivery problems.

---

### 3. Tight Coupling of Operations

Currently:

```text
Email + DB Save + Push Notification
```

all happen together inside the same loop.

If one operation fails:

- entire flow becomes unstable
- retries become difficult

---

### 4. No Retry Mechanism

If email service temporarily fails:

- notifications are lost
- no automatic retry exists

This reduces reliability.

---

### 5. High Load on External Email API

Calling email API 50,000 times continuously may:

- exceed rate limits
- cause throttling
- increase failures

---

### 6. Poor Scalability

As student count grows:

- processing time increases linearly
- server resources become overloaded

This design does not scale well.

---

# What Happens if 200 Email Calls Fail?

If logs indicate that email sending failed for 200 students midway:

- database may already contain notification entries
- in-app notification may already be delivered
- email delivery becomes inconsistent

This creates data mismatch across systems.

---

# Should Saving to DB and Sending Email Happen Together?

No, they should not happen together synchronously.

They should be separated.

---

## Why?

Saving notifications to the database is a critical operation because it acts as the source of truth.
Email sending is a secondary asynchronous operation.

If email fails temporarily, the notification should still exist in the database.

Therefore:

```text
DB save should succeed first
Email delivery should happen independently
```

This improves:

- reliability
- fault tolerance
- retry handling
- scalability

---

# Recommended Architecture

A better architecture is:

```text
HR Clicks Notify All
        ↓
Create Notification Records in DB
        ↓
Publish Jobs to Queue
        ↓
Worker Services Process Jobs
        ↓
Email Service / Push Notification Service
```

---

# Use Message Queues

A message queue system should be introduced, such as:

- RabbitMQ
- Kafka
- AWS SQS

Queues allow asynchronous processing.

---

# Revised Design

## Step 1: Save Notifications in DB

First save all notifications.

This guarantees persistence.

---

## Step 2: Push Jobs to Queue

Separate jobs are added for:

- email sending
- app notification delivery

---

## Step 3: Workers Process Jobs

Background workers process jobs asynchronously.

---

# New Pseudocode

```python
function notify_all(student_ids, message):

    notification_ids = []

    # Step 1: Save notifications in DB
    for student_id in student_ids:

        notification_id = save_notification_to_db(
            student_id,
            message,
            status="PENDING"
        )

        notification_ids.append(notification_id)

    # Step 2: Push jobs to queue
    for notification_id in notification_ids:

        publish_to_email_queue(notification_id)

        publish_to_push_queue(notification_id)

    return "Notifications queued successfully"
```

---

# Email Worker

```python
function email_worker():

    while true:

        job = consume_email_queue()

        try:

            send_email(job.student_id, job.message)

            update_status(job.id, "EMAIL_SENT")

        except Exception:

            retry_job(job)
```

---

# Push Notification Worker

```python
function push_worker():

    while true:

        job = consume_push_queue()

        try:

            push_to_app(job.student_id, job.message)

            update_status(job.id, "PUSH_SENT")

        except Exception:

            retry_job(job)
```

---

