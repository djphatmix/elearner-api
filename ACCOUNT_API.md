# Account Management API

**Super Admin endpoints for managing school accounts.**

## Endpoints

### 1. Create Account
**POST** `/api/accounts`

Creates a new school account with its first administrator.

**Request:**
```json
{
  "administrator": {
    "firstName": "Jane",
    "lastName": "Dlamini",
    "contactNumber": "5551234567",
    "emailAddress": "jane@school.test"
  },
  "school": {
    "name": "Riverside Primary",
    "type": "PRIMARY",
    "registrationNumber": "REG123",
    "principal": "Dr. Smith",
    "emailAddress": "admin@school.test",
    "contactNumber": "5551234567",
    "website": "https://school.test",
    "address": "123 Main St",
    "city": "City Name",
    "province": "Province",
    "postalCode": "12345"
  }
}
```

**Response:** `201 Created`
```json
{
  "id": "1",
  "name": "Riverside Primary",
  "accountStatus": "ACTIVE"
}
```

---

### 2. List Accounts
**GET** `/api/accounts?search=&page=0&size=10`

Lists all school accounts paginated and searchable. Sorted by newest first.

**Query Parameters:**
- `search` (optional): Search by account name, account email, or administrator name/email
- `page` (default: 0): Page number (0-indexed)
- `size` (default: 10): Items per page

**Response:** `200 OK`
```json
{
  "accounts": [
    {
      "id": "1",
      "name": "Riverside Primary",
      "createdAt": "2026-12-07T16:00:00Z",
      "status": "ACTIVE"
    }
  ],
  "total": 1,
  "pageNumber": 0,
  "pageSize": 10
}
```

---

### 3. Get Account Details
**GET** `/api/accounts/{id}`

Gets account details.

**Response:** `200 OK`
```json
{
  "id": "1",
  "name": "Riverside Primary",
  "accountStatus": "ACTIVE"
}
```

---

### 4. Update Account
**PUT** `/api/accounts/{id}`

Updates account name and status.

**Request:**
```json
{
  "name": "Riverside Primary School",
  "status": "ACTIVE"
}
```

**Response:** `200 OK` (returns updated account details)
```json
{
  "id": "1",
  "name": "Riverside Primary School",
  "accountStatus": "ACTIVE"
}
```

**Error Responses:**
- `404 Not Found`: Account does not exist
- `409 Conflict`: Email already in use by another user (if changed)

---

Administrator management is handled by the profile service (an administrator is a profile with role `ADMIN`).

---

## Business Rules

Based on requirements SA-1 to SA-10, USR-1, USR-11:

1. **School Accounts**: Only the super admin creates accounts. Schools are separate with isolated data and users.
3. **Administrators**: Profiles with the `ADMIN` role. Administrator management is handled by the profile service.
4. **Email Uniqueness**: Email addresses are unique across all users (all roles, all schools).
5. **Account Suspension**: Suspending an account locks out all users of that school until reactivated.
6. **Last Administrator**: Cannot suspend or remove the last active administrator.
7. **Status Inheritance**: When an account is suspended, all its users are denied sign-in with a clear message.
8. **Created/Last Login**: All profiles record when they were created and last signed in.

## Implementation Notes

- All endpoints require super admin authentication (not yet implemented in the API).
- Email addresses are normalized to lowercase.
- Contact numbers are optional for accounts.
- Timestamps are in ISO 8601 format with timezone (UTC).
- Errors follow the standard error response format: `{"status":"error","message":"..."}`
