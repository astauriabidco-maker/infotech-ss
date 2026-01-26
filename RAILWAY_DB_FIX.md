# Fix Railway Database Connection

## Problem
Spring Boot JDBC needs the URL in format `jdbc:postgresql://...` but Railway provides `postgresql://...`

## Solution
Railway needs a custom variable that transforms DATABASE_URL to JDBC format.

## Steps in Railway Dashboard

1. Go to your backend service → **Variables** tab

2. Click **+ New Variable** 

3. Add this **template variable**:
   - Variable Name: `JDBC_DATABASE_URL`
   - Variable Value: `jdbc:${{Postgres.DATABASE_URL}}`
   
   This will automatically prefix Railway's PostgreSQL DATABASE_URL with "jdbc:"

4. **Save** and **Redeploy**

## Verification
After deployment, check logs for:
- ✅ `HikariPool-1 - Start completed`
- ✅ `Started InfotechApplication`
- ❌ No more "Driver claims to not accept jdbcUrl" errors

## Alternative if template doesn't work
If Railway doesn't support template syntax, manually create:
```
JDBC_DATABASE_URL=jdbc:postgresql://postgres.railway.internal:5432/railway
```
Using the actual values from your PostgreSQL service.
