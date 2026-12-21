package pl.cinkus.IdentityService.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.grpc.server.service.GrpcService;
import pl.cinkus.IdentityService.service.IdentityService;
import pl.cinkus.grpc.GetUserInstallationIdResponse;
import pl.cinkus.grpc.GetUserInstallationIdRequest;
import pl.cinkus.grpc.InstallationIdServiceGrpc;

import java.util.UUID;

@GrpcService
@RequiredArgsConstructor
public class InstallationIdGrpcService extends InstallationIdServiceGrpc.InstallationIdServiceImplBase {
    private final IdentityService identityService;

    @Override
    public void getUserInstallationId(
            GetUserInstallationIdRequest request,
            StreamObserver<GetUserInstallationIdResponse> responseObserver
    ) {
        try {
            UUID userId = UUID.fromString(request.getUserId());
            String installationId = identityService.getInstallationId(userId);

            if (installationId == null || installationId.isBlank()) {
                responseObserver.onError(
                        Status.NOT_FOUND.asRuntimeException()
                );
                return;
            }

            responseObserver.onNext(
                    GetUserInstallationIdResponse.newBuilder()
                            .setInstallationId(installationId)
                            .build());
            responseObserver.onCompleted();
        } catch (IllegalArgumentException exception) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription("Invalid user ID")
                            .asRuntimeException()
            );
        }
    }
}
