import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

import org.hyperledger.fabric.client.Contract;
import org.hyperledger.fabric.client.Gateway;
import org.hyperledger.fabric.client.identity.Identities;
import org.hyperledger.fabric.client.identity.Signers;
import org.hyperledger.fabric.client.identity.X509Identity;

import com.google.gson.Gson;

import io.grpc.ChannelCredentials;
import io.grpc.Grpc;
import io.grpc.ManagedChannel;
import io.grpc.TlsChannelCredentials;

public final class App {
    // percorso assoluto alla rete
    private static final Path PATH_TO_TEST_NETWORK = Paths.get("/home/riky/fabric-samples/test-network");

    private static final String CHANNEL_NAME = System.getenv().getOrDefault("CHANNEL_NAME", "mychannel");
    private static final String CHAINCODE_NAME = System.getenv().getOrDefault("CHAINCODE_NAME", "basic");

    private static final String PEER_ENDPOINT = "localhost:7051";
    private static final String OVERRIDE_AUTH = "peer0.org1.example.com";

    // Nomi transazioni basilico
    private static final String[] txNames = {
        "CreateTracking",
        "UpdateTracking",
        "StopTracking",
        "GetActualTracking",
        "GetHistory",
        "TransferTracking"
    };

    private static final Gson gson = new Gson();
    
    public static void main(final String[] args) throws Exception {
        ChannelCredentials credentials = TlsChannelCredentials.newBuilder()
            .trustManager(PATH_TO_TEST_NETWORK.resolve(Paths.get(
                "organizations/peerOrganizations/org1.example.com/" +
                "peers/peer0.org1.example.com/tls/ca.crt"))
                .toFile())
            .build();

        ManagedChannel channel = Grpc.newChannelBuilder(PEER_ENDPOINT, credentials)
            .overrideAuthority(OVERRIDE_AUTH)
            .build();

        try {
            // Org1
            Gateway.Builder builderOrg1 = Gateway.newInstance()
                .identity(new X509Identity("Org1MSP",
                        Identities.readX509Certificate(
                            Files.newBufferedReader(PATH_TO_TEST_NETWORK.resolve(Paths.get(
                                "organizations/peerOrganizations/org1.example.com/" +
                                "users/User1@org1.example.com/msp/signcerts/cert.pem"
                            )))
                        )))
                .signer(Signers.newPrivateKeySigner(Identities.readPrivateKey(Files.newBufferedReader(
                    Files.list(PATH_TO_TEST_NETWORK.resolve(Paths.get(
                        "organizations/peerOrganizations/org1.example.com/" +
                        "users/User1@org1.example.com/msp/keystore"))).findFirst().orElseThrow()))))
                .connection(channel)
                .evaluateOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
                .endorseOptions(options -> options.withDeadlineAfter(15, TimeUnit.SECONDS))
                .submitOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
                .commitStatusOptions(options -> options.withDeadlineAfter(1, TimeUnit.MINUTES));

            // Org2
            Gateway.Builder builderOrg2 = Gateway.newInstance()
                .identity(new X509Identity("Org2MSP",
                        Identities.readX509Certificate(
                            Files.newBufferedReader(PATH_TO_TEST_NETWORK.resolve(Paths.get(
                                "organizations/peerOrganizations/org2.example.com/" +
                                "users/User1@org2.example.com/msp/signcerts/cert.pem"
                            )))
                        )))
                .signer(Signers.newPrivateKeySigner(Identities.readPrivateKey(Files.newBufferedReader(
                    Files.list(PATH_TO_TEST_NETWORK.resolve(Paths.get(
                        "organizations/peerOrganizations/org2.example.com/" +
                        "users/User1@org2.example.com/msp/keystore"))).findFirst().orElseThrow()))))
                .connection(channel)
                .evaluateOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
                .endorseOptions(options -> options.withDeadlineAfter(15, TimeUnit.SECONDS))
                .submitOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
                .commitStatusOptions(options -> options.withDeadlineAfter(1, TimeUnit.MINUTES));

            try (Gateway gatewayOrg1 = builderOrg1.connect();
                 Gateway gatewayOrg2 = builderOrg2.connect()) {

                Contract contractOrg1 = gatewayOrg1.getNetwork(CHANNEL_NAME).getContract(CHAINCODE_NAME);
                Contract contractOrg2 = gatewayOrg2.getNetwork(CHANNEL_NAME).getContract(CHAINCODE_NAME);

                Scanner scanner = new Scanner(System.in);

                while (true) {
                    // Scelta organizzazione CON NOMI MODIFICATI
                    System.out.println("Choose the interacting organization");
                    System.out.println("0: Pittaluga & fratelli, 1: Supermarket");
                    String orgIndex = scanner.next();
                    Contract interactingContract;
                    switch (orgIndex) {
                        case "0": interactingContract = contractOrg1; break;
                        case "1": interactingContract = contractOrg2; break;
                        default: throw new Exception("Wrong organization index");
                    }

                    // MENU LIMITATO PER SUPERMARKET
                    System.out.println("Choose the transaction:");
                    
                    String txName;
                    if (orgIndex.equals("1")) { // Se è Supermarket (Org2)
                        System.out.println("2: StopTracking");
                        System.out.println("4: GetHistory");
                        String txIndex = scanner.next();
                        switch (txIndex) {
                            case "2": txName = "StopTracking"; break;
                            case "4": txName = "GetHistory"; break;
                            default: 
                                System.err.println("ERROR: Invalid transaction. Supermarket can only use StopTracking (2) or GetHistory (4)");
                                continue; // Torna all'inizio del loop
                        }
                    } else { // Se è Pittaluga & fratelli (Org1)
                        for (int i = 0; i < txNames.length; i++) {
                            System.out.println(i + ": " + txNames[i]);
                        }
                        String txIndex = scanner.next();
                        txName = txNames[Integer.parseInt(txIndex)];
                    }

                    byte[] result;

                    // RESTO DEL SWITCH INVARIATO
                    switch (txName) {
                        case "CreateTracking":
                            System.out.println("Insert QR code:");
                            String qr = scanner.next();
                            System.out.println("Insert extra info (or press enter for none):");
                            scanner.nextLine(); // Consuma il newline rimasto
                            String extraInfo = scanner.nextLine().trim(); // Usa nextLine per permettere spazi

                            try {
                                // PASSA solo QR e extraInfo, non più il GPS
                                result = interactingContract.submitTransaction("CreateTracking", qr, extraInfo);
                                System.out.println("SUCCESS: " + new String(result, StandardCharsets.UTF_8));
                            } catch (org.hyperledger.fabric.client.EndorseException e) {
                                // Per EndorseException, usa getDetails() per vedere il messaggio del chaincode
                                String details = e.getDetails() != null ? e.getDetails().toString() : "";
                                
                                if (details.contains("This QR code is not available") ||
                                    details.contains("QR_NOT_AVAILABLE") ||
                                    details.contains("already used by another plant")) {
                                    System.err.println("ERROR: QR code not available - already used by another plant");
                                } else {
                                    System.err.println("ERROR CreateTracking: Failed to create tracking");
                                }
                            } catch (Exception e) {
                                System.err.println("ERROR CreateTracking: " + e.getMessage());
                            }
                            break;

                        case "UpdateTracking":
                            System.out.println("Insert QR code:");
                            qr = scanner.next();
                            System.out.println("Insert new GPS position:");
                            String gps = scanner.next();
                            System.out.println("Insert new extra info (or press enter to keep current):");
                            scanner.nextLine(); // Consuma il newline rimasto
                            extraInfo = scanner.nextLine().trim(); // Usa nextLine per permettere spazi
                            
                            try {
                                result = interactingContract.submitTransaction("UpdateTracking", qr, gps, extraInfo);
                                System.out.println("SUCCESS: " + new String(result, StandardCharsets.UTF_8));
                            } catch (org.hyperledger.fabric.client.EndorseException e) {
                                String details = e.getDetails() != null ? e.getDetails().toString() : "";
                                
                                if (details.contains("You don\\'t have the permission to operate this transaction")) {
                                    System.err.println("ERROR: You don't have the permission to operate this transaction");
                                } else if (details.contains("No tracking found") || details.contains("QR_NOT_FOUND")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR UpdateTracking: " + e.getMessage());
                                }
                                
                                System.err.flush();
                                System.out.flush();
                                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                                
                            } catch (Exception e) {
                                System.err.println("ERROR UpdateTracking: " + e.getMessage());
                                System.err.flush();
                                System.out.flush();
                                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                            }
                            break;

                        case "StopTracking":
                            System.out.println("Insert QR code:");
                            qr = scanner.next();

                            try {
                                result = interactingContract.submitTransaction("StopTracking", qr);
                                System.out.println("SUCCESS: " + new String(result, StandardCharsets.UTF_8));
                            } catch (org.hyperledger.fabric.client.EndorseException e) {
                                String details = e.getDetails() != null ? e.getDetails().toString() : "";
                                
                                if (details.contains("You don\\'t have the permission to operate this transaction")) {
                                    System.err.println("ERROR: You don't have the permission to operate this transaction");
                                } else if (details.contains("No plant found for selected QR")) {
                                    System.err.println("ERROR: No plant found for selected QR");
                                } else {
                                    System.err.println("ERROR StopTracking: " + e.getMessage());
                                }
                                
                                System.err.flush();
                                System.out.flush();
                                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                                
                            } catch (Exception e) {
                                System.err.println("ERROR StopTracking: " + e.getMessage());
                                System.err.flush();
                                System.out.flush();
                                try { Thread.sleep(100); } catch (InterruptedException ignored) {}
                            }
                            break;

                        case "GetActualTracking":
                            System.out.println("Insert QR code:");
                            qr = scanner.next();
                            
                            try {
                                result = interactingContract.evaluateTransaction("GetActualTracking", qr);
                                System.out.println("SUCCESS: Current tracking: " + new String(result, StandardCharsets.UTF_8));
                            } catch (org.hyperledger.fabric.client.GatewayException e) {
                                if (e.getMessage().contains("No tracking found")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR GetActualTracking: " + e.getMessage());
                                }
                            } catch (Exception e) {
                                String errorMessage = e.getMessage();
                                if (errorMessage.contains("No tracking found")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR GetActualTracking: " + errorMessage);
                                }
                            }
                            break;

                        case "GetHistory":
                            System.out.println("Insert QR code:");
                            qr = scanner.next();
                            
                            try {
                                result = interactingContract.evaluateTransaction("GetHistory", qr);
                                String historyText = new String(result, StandardCharsets.UTF_8);
                                System.out.println("SUCCESS: History:");
                                System.out.println(historyText); // Stampa il formato già preparato dal chaincode
                            } catch (org.hyperledger.fabric.client.GatewayException e) {
                                if (e.getMessage().contains("No tracking found")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR GetHistory: " + e.getMessage());
                                }
                            } catch (Exception e) {
                                String errorMessage = e.getMessage();
                                if (errorMessage.contains("No tracking found")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR GetHistory: " + errorMessage);
                                }
                            }
                            break;

                        case "TransferTracking":
                            System.out.println("Insert QR code:");
                            qr = scanner.next();
                            System.out.println("Insert new organization:");
                            System.out.println("0: Pittaluga & fratelli");
                            System.out.println("1: Supermarket");
                            String orgChoice = scanner.next();
                            
                            String newOrgMSP;
                            String orgName;
                            
                            switch (orgChoice) {
                                case "0":
                                    newOrgMSP = "Org1MSP";
                                    orgName = "Pittaluga & fratelli";
                                    break;
                                case "1":
                                    newOrgMSP = "Org2MSP";
                                    orgName = "Supermarket";
                                    break;
                                default:
                                    System.err.println("ERROR: Invalid organization choice. Use 0 for Pittaluga & fratelli or 1 for Supermarket.");
                                    continue; // Torna all'inizio del loop principale
                            }
                            
                            try {
                                result = interactingContract.submitTransaction("TransferTracking", qr, newOrgMSP);
                                System.out.println("SUCCESS: Plant transferred to " + orgName + " - " + new String(result, StandardCharsets.UTF_8));
                            } catch (org.hyperledger.fabric.client.EndorseException e) {
                                String details = e.getDetails() != null ? e.getDetails().toString() : "";
                                
                                if (details.contains("You don\\'t have the permission to operate this transaction")) {
                                    System.err.println("ERROR: You don't have the permission to operate this transaction");
                                } else if (details.contains("No tracking found") || details.contains("QR_NOT_FOUND")) {
                                    System.err.println("ERROR: No tracking found for QR code: " + qr);
                                } else {
                                    System.err.println("ERROR TransferTracking: " + e.getMessage());
                                }
                                
                                System.err.flush();
                                System.out.flush();
                                
                            } catch (Exception e) {
                                System.err.println("ERROR TransferTracking: " + e.getMessage());
                                System.err.flush();
                                System.out.flush();
                            }
                            break;
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("GLOBAL ERROR: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}