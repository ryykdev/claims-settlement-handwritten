# API Routes

## health check 
```bash
curl -i http://localhost:8000/actuator/health
```

## ingest
```bash
curl -i -X POST "http://localhost:8000/ingest"
```

## claims
GET
```bash
curl -i -X GET "http://localhost:8000/claims"
```
### by type
```bash
curl -i -X GET "http://localhost:8000/claims?type=PARTIAL_DAMAGE"
```
### by status
```bash
curl -i -X GET "http://localhost:8000/claims?status=INVESTIGATION"
```
### by type and status
```bash
curl -i -X GET "http://localhost:8000/claims?type=PARTIAL_DAMAGE&status=INVESTIGATION"
```

## contracts
GET all
```bash
curl http://localhost:8080/contracts
```
GET by id
```bash
curl http://localhost:8080/contracts/ELV-100455
````

## decide
POST lets decide a claim
```bash
curl -i -X POST "http://localhost:8000/claims/780110/decision"
```
POST on a final claim should return 409 CONFLICT
```bash
curl -i -X POST "http://localhost:8000/claims/778120/decision"
```