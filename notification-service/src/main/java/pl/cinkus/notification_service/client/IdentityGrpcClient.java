package pl.cinkus.notification_service.client;

import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;
import pl.cinkus.grpc.GetUserInstallationIdRequest;
import pl.cinkus.grpc.GetUserInstallationIdResponse;
import pl.cinkus.grpc.InstallationIdServiceGrpc;

import java.util.UUID;

@Component
public class IdentityGrpcClient {
    private final InstallationIdServiceGrpc.InstallationIdServiceBlockingStub installationIdStub;

    public IdentityGrpcClient(GrpcChannelFactory channelFactory) {
        this.installationIdStub = InstallationIdServiceGrpc.newBlockingStub(
                channelFactory.createChannel("identity")
        );
    }

    public String getInstallationId(UUID userId) {
        GetUserInstallationIdResponse response =
                installationIdStub.getUserInstallationId(
                        GetUserInstallationIdRequest.newBuilder()
                                .setUserId(userId.toString())
                                .build()
                );

        return response.getInstallationId();
    }
}
