package contract;

public final class ContractService {
    public enum Decision { READY_FOR_HANDOFF, WAITING_FOR_BUYER_UPDATE }

    public record Order(String orderId, String sellerAsset, String buyerUpdate) {}

    public Decision decide(Order order) {
        if (order.sellerAsset() == null || order.sellerAsset().isBlank()) {
            throw new IllegalArgumentException("seller asset is required");
        }
        return order.buyerUpdate() == null || order.buyerUpdate().isBlank()
                ? Decision.WAITING_FOR_BUYER_UPDATE : Decision.READY_FOR_HANDOFF;
    }

    public String objectKey(Order order) {
        if (decide(order) != Decision.READY_FOR_HANDOFF) {
            throw new IllegalStateException("order is not ready");
        }
        return "orders/" + order.orderId() + "/signed-contract.pdf";
    }
}
