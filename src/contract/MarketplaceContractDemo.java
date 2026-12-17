package contract;

public final class MarketplaceContractDemo {
    public static void main(String[] args) throws Exception {
        String apiKey = required("INFRAI_API_KEY");
        String bucket = required("INFRAI_BUCKET");
        String baseUrl = System.getenv().getOrDefault("INFRAI_BASE_URL", "https://api.infrai.cc");
        String cert = required("SELLER_CERT_PEM");
        String privateKey = required("SELLER_KEY_PEM");
        ContractService.Order order = new ContractService.Order("order-1042", "seller-asset", "approved");
        ContractService service = new ContractService();
        String key = service.objectKey(order);
        InfraiClient infrai = new InfraiClient(baseUrl, apiKey);
        infrai.createBucket(bucket);
        String generated = infrai.generate("# Marketplace contract\n\nOrder: " + order.orderId());
        String signed = infrai.sign(dataBase64(generated), cert, privateKey);
        infrai.putObject(bucket, key, dataBase64(signed));
        String link = infrai.presignGet(bucket, key);
        System.out.println("order=" + order.orderId());
        System.out.println("object_key=" + key);
        System.out.println("download=" + link);
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value;
    }

    private static String dataBase64(String dataUrl) {
        int separator = dataUrl.indexOf(",");
        if (!dataUrl.startsWith("data:") || separator < 0) {
            throw new IllegalArgumentException("Infrai PDF payload is not a data URL");
        }
        return dataUrl.substring(separator + 1);
    }
}
