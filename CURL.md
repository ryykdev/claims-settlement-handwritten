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
### by state
```bash
curl -i -X GET "http://localhost:8000/claims?state=INVESTIGATION"
```
### by type and state
```bash
curl -i -X GET "http://localhost:8000/claims?type=PARTIAL_DAMAGE&state=INVESTIGATION"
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
POST on a claim in final state should return 409 CONFLICT
```bash
curl -i -X POST "http://localhost:8000/claims/778120/decision"
```