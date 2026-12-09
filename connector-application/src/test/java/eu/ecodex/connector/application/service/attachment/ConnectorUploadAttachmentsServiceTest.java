/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.attachment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

@SuppressWarnings("DataFlowIssue")

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorUploadAttachmentsService")
public class ConnectorUploadAttachmentsServiceTest {
    @Mock
    private ConnectorMessageAttachmentRepository attachmentRepository;
    @Mock
    private ConnectorFileStorageProvider storageProvider;
    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private ConnectorUploadAttachmentsService uploadAttachmentsService;

    private Path provideTemporaryPath() throws IOException {
        var tempPath = Files.createTempFile("test-upload-", ".txt");
        Files.writeString(tempPath, "test content", StandardOpenOption.WRITE);

        return tempPath;
    }

    private FileUploadCommand command(String filename) throws IOException {
        return new FileUploadCommand(filename, 100L, "text/plain", provideTemporaryPath(), "test");
    }

    @Nested
    @DisplayName("when the upload succeeds")
    class WhenUploadSucceeds {
        @Test
        void should_keep_the_files_and_the_order_of_the_commands() throws IOException {
            when(attachmentRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            var attachments = uploadAttachmentsService.execute(
                List.of(command("a.txt"), command("b.txt"), command("c.txt")));

            assertThat(attachments).extracting(ConnectorMessageAttachment::name)
                                   .containsExactly("a.txt", "b.txt", "c.txt");
            verify(storageProvider, never()).deleteByIdentifier(any());
        }

        @Test
        void should_upload_the_attachments() throws IOException {
            var savedAttachment = MessageAttachmentTestFixtures.createPersistedAttachment();
            when(attachmentRepository.save(any())).thenReturn(savedAttachment);
            when(storageProvider.save(
                any(),
                (Path) any()
            )).thenReturn(savedAttachment.identifier());

            var fileUploadCommand = new FileUploadCommand(
                "test_attachment.txt",
                100L,
                "text/plain",
                provideTemporaryPath(),
                "test_message"
            );

            var attachments = uploadAttachmentsService.execute(List.of(fileUploadCommand));

            assertThat(attachments).isNotNull();
            assertThat(attachments).hasSize(1);

            var attachment = attachments.getFirst();
            assertThat(attachment.identifier()).endsWith("test_attachment");
            assertThat(attachment.name()).isEqualTo("test_attachment.txt");
            assertThat(attachment.contentType()).isEqualTo("text/plain");
            assertThat(attachment.size()).isEqualTo(100L);
            assertThat(attachment.createdAt()).isNotNull();
            assertThat(attachment.updatedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("transaction")
    class Transaction {
        @Test
        void should_copy_the_files_before_the_transaction_and_save_the_attachments_in_it()
            throws IOException {
            when(attachmentRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

            uploadAttachmentsService.execute(List.of(command("a.txt"), command("b.txt")));

            var order = inOrder(storageProvider, transactionManager, attachmentRepository);
            order.verify(storageProvider, times(2)).save(any(), (Path) any());
            order.verify(transactionManager).getTransaction(any());
            order.verify(attachmentRepository, times(2)).save(any());
            order.verify(transactionManager).commit(any());
        }

        @Test
        void should_not_open_a_transaction_when_a_file_cannot_be_uploaded() throws IOException {
            doThrow(new IllegalStateException("storage down"))
                .when(storageProvider).save(any(), (Path) any());

            var commands = List.of(command("a.txt"));

            assertThatThrownBy(() -> uploadAttachmentsService.execute(commands))
                .isInstanceOf(ConnectorMessageAttachmentException.class);

            verifyNoInteractions(transactionManager, attachmentRepository);
        }

        @Test
        void should_roll_back_and_remove_the_files_when_the_attachments_cannot_be_saved()
            throws IOException {
            when(attachmentRepository.save(any()))
                .thenThrow(new IllegalStateException("database down"));

            var commands = List.of(command("a.txt"), command("b.txt"));

            assertThatThrownBy(() -> uploadAttachmentsService.execute(commands))
                .isInstanceOf(ConnectorMessageAttachmentException.class)
                .hasMessageContaining("database down");

            verify(transactionManager).rollback(any());
            verify(transactionManager, never()).commit(any());
            verify(storageProvider, times(2)).deleteByIdentifier(any());
        }
    }

    @Nested
    @DisplayName("when the upload fails")
    class WhenUploadFails {
        @Test
        void should_fail_when_the_storage_provider_fails() throws IOException {
            doThrow(RuntimeException.class).when(storageProvider).save(any(), (Path) any());

            var tempFile = provideTemporaryPath();
            var commands = List.of(new FileUploadCommand(
                "test_attachment.txt",
                100L,
                "text/plain",
                tempFile,
                "test_message"
            ));

            assertThatThrownBy(() -> uploadAttachmentsService.execute(commands))
                .isInstanceOf(ConnectorMessageAttachmentException.class);
        }

        @Test
        void should_remove_the_files_already_uploaded_when_a_later_upload_fails()
            throws IOException {
            var uploaded = new ArrayList<String>();
            when(storageProvider.save(any(), (Path) any())).thenAnswer(invocation -> {
                ConnectorMessageAttachment attachment = invocation.getArgument(0);
                uploaded.add(attachment.identifier());
                if (uploaded.size() == 3) {
                    throw new IllegalStateException("storage down");
                }
                return attachment.identifier();
            });

            var commands = List.of(command("a.txt"), command("b.txt"), command("c.txt"));

            assertThatThrownBy(() -> uploadAttachmentsService.execute(commands))
                .isInstanceOf(ConnectorMessageAttachmentException.class)
                .hasMessageContaining("storage down");

            // the two uploaded files and the one whose upload failed
            assertThat(uploaded).hasSize(3);
            uploaded.forEach(identifier -> verify(storageProvider).deleteByIdentifier(identifier));
            verifyNoInteractions(attachmentRepository);
        }

        @Test
        void should_keep_the_failure_when_an_uploaded_file_cannot_be_removed()
            throws IOException {
            when(storageProvider.save(any(), (Path) any()))
                .thenReturn("saved")
                .thenThrow(new IllegalStateException("storage down"));
            doThrow(new IllegalStateException("cannot delete"))
                .when(storageProvider).deleteByIdentifier(any());

            var commands = List.of(command("a.txt"), command("b.txt"));

            assertThatThrownBy(() -> uploadAttachmentsService.execute(commands))
                .isInstanceOf(ConnectorMessageAttachmentException.class)
                .hasMessageContaining("storage down");

            verify(storageProvider, times(2)).deleteByIdentifier(any());
        }

        @Test
        void should_fail_when_the_upload_commands_are_null() {
            assertThatThrownBy(() -> uploadAttachmentsService.execute(null))
                .isInstanceOf(NullPointerException.class);
        }
    }
}
