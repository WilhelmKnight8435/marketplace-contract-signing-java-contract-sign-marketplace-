package contract;

public final class ContractServiceTest {
    public static void main(String[] args) {
        ContractService service = new ContractService();
        ContractService.Order order = new ContractService.Order("order-1042", "seller-pdf", "approved");
        require(service.decide(order) == ContractService.Decision.READY_FOR_HANDOFF, "approved buyer update must hand off");
        require(service.objectKey(order).equals("orders/order-1042/signed-contract.pdf"), "key must bind to order");
        ContractService.Order pending = new ContractService.Order("order-1043", "seller-pdf", "");
        require(service.decide(pending) == ContractService.Decision.WAITING_FOR_BUYER_UPDATE, "empty update must wait");
        System.out.println("ContractServiceTest: PASS");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
