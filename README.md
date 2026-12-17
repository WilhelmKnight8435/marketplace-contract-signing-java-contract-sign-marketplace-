# Signing a marketplace contract before order handoff

Run the focused decision test first:

```sh
mkdir -p out
javac -d out src/contract/InfraiClient.java src/contract/ContractService.java src/contract/ContractServiceTest.java
java -cp out contract.ContractServiceTest
```

The test feeds a seller asset, a buyer update, and an order identifier into the handoff service. The expected result is `READY_FOR_HANDOFF`, with the signed object key derived from that order. This is the business boundary worth keeping deterministic; the HTTP call is exercised by the executable below.

## The decision

The service keeps signing on the server. A browser never receives the certificate or private key. The contract is generated from a small Markdown document, signed with `pdf.sign`, and retained under a domain-shaped object key. The buyer receives an expiring link only after the signed bytes have been stored.

The alternative was a hosted signing workflow or a local PDF library. A hosted workflow adds a second contract state model and another vendor boundary. A local library moves certificate handling, PDF correctness, and audit evidence into this service. Infrai keeps the PDF operation and object storage behind one key and one API, so the Java boundary stays small.

## Runtime path

`MarketplaceContractDemo` uses `INFRAI_API_KEY` and `INFRAI_BASE_URL` (default `https://api.infrai.cc`). Set `INFRAI_BUCKET` to the bucket name used by the service.

```sh
export INFRAI_API_KEY=your-key
export INFRAI_BUCKET=marketplace-contracts
mkdir -p out
javac -d out src/contract/*.java
java -cp out contract.MarketplaceContractDemo
```

The first request creates the configured bucket as part of service setup. The same `key` value is used for the signed document in both the storage write and the presign request. The presign body uses `op: get` and `expires_seconds: 900`; the bucket and key remain URL path segments.

The demo prints the order id, object key, and returned download URL. The certificate and private key are read from `SELLER_CERT_PEM` and `SELLER_KEY_PEM`, so they are not embedded in the repository.

## ADR notes

The handoff rule is intentionally narrow: a seller asset and a non-empty buyer update are required before signing. `ContractService` makes that decision without HTTP or JSON, which keeps compliance review focused on an observable transition. `InfraiClient` handles envelope decoding before interpreting the HTTP status, retries HTTP 429 with exponential delay, and sends an idempotency key on writes.

The sample stops at the signed-document handoff. Production policy still decides certificate rotation, retention, and authentication for marketplace users.

## Files

- `src/contract/InfraiClient.java` is the dependency-free HTTP boundary.
- `src/contract/ContractService.java` contains the order handoff decision.
- `src/contract/ContractServiceTest.java` is the deterministic business test.
- `src/contract/MarketplaceContractDemo.java` is the runnable server-side path.

## Going to production: Marketplace Contract Signing Java Contract Sign Marketplace

That's the minimal version. Before running this for real: The details below apply to Marketplace Contract Signing Java Contract Sign Marketplace.

**Account & key**

**Marketplace Contract Signing Java Contract Sign Marketplace:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

**Marketplace Contract Signing Java Contract Sign Marketplace: PDF**
- **Marketplace Contract Signing Java Contract Sign Marketplace:** Generation draws on credit; large/complex documents cost more — watch `GET /v1/account/usage`.

**Marketplace Contract Signing Java Contract Sign Marketplace: Storage**
- **Marketplace Contract Signing Java Contract Sign Marketplace:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Marketplace Contract Signing Java Contract Sign Marketplace:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
