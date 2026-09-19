package com.ldyn.media.application;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.certificate.application.CertificateService;
import com.ldyn.media.domain.*;
import com.ldyn.media.domain.MediaRules.Purpose;
import com.ldyn.media.infrastructure.*;
import java.io.InputStream;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaService {
    public record AuthorizedUpload(UUID id, String method, String url, long expiresInSeconds) { }
    private final CatalogService catalog; private final CertificateService certificates; private final MediaRepository repository;
    private final ObjectStorage storage; private final MediaProperties limits; private final Clock clock;
    public MediaService(CatalogService catalog, CertificateService certificates, MediaRepository repository, ObjectStorage storage, MediaProperties limits, Clock clock) { this.catalog=catalog; this.certificates=certificates; this.repository=repository; this.storage=storage; this.limits=limits; this.clock=clock; }

    @Transactional public AuthorizedUpload authorize(UUID product, UUID certificate, UUID actor, Purpose purpose, String type, long size, String filename, String checksum) {
        catalog.requireEditableProduct(product); purpose.validate(type, filename);
        if (size < 1 || size > limits.limit(purpose)) throw MediaFailure.tooLarge();
        if (purpose.certificate()) { if (certificate == null || certificates.require(product, certificate) == null) throw MediaFailure.missing(); }
        else if (certificate != null) throw MediaFailure.invalid();
        if (checksum != null && !checksum.matches("[0-9a-fA-F]{64}")) throw MediaFailure.invalid();
        if (!purpose.certificate() && repository.mediaCount(product) >= limits.maxMedia()) throw MediaFailure.tooLarge();
        UUID id=UUID.randomUUID(); Instant expiry=clock.instant().plus(limits.uploadTtl()); String key=UUID.randomUUID().toString().replace("-", "");
        repository.insertUpload(new MediaRepository.Upload(id, product, certificate, key, purpose, type, size, checksum == null ? null : checksum.toLowerCase(Locale.ROOT), "PENDING", actor, expiry), clock.instant());
        return new AuthorizedUpload(id, storage.target(id).method(), storage.target(id).url(), limits.uploadTtl().toSeconds());
    }

    @Transactional public void put(UUID upload, UUID actor, InputStream body) {
        var row = owner(upload, actor); if (!row.state().equals("PENDING") || row.expiresAt().isBefore(clock.instant())) throw MediaFailure.conflict();
        storage.put(row.key(), body, row.declaredSize());
    }

    @Transactional public void finalizeUpload(UUID upload, UUID actor, UUID product, String kind, int order, boolean primary, Map<String,String> alt, UUID zoomUpload) {
        catalog.requireEditableProduct(product);
        var row=owner(upload, actor); if (!row.productId().equals(product) || row.purpose().certificate() || !row.state().equals("PENDING") || row.expiresAt().isBefore(clock.instant())) throw MediaFailure.conflict();
        var inspected=storage.inspect(row.key(), row.declaredType(), row.declaredSize());
        if (row.expectedChecksum()!=null && !row.expectedChecksum().equals(inspected.sha256())) throw MediaFailure.invalid();
        if (zoomUpload != null && row.purpose()!=Purpose.PRODUCT_IMAGE) throw MediaFailure.invalid();
        Map<String,String> translations=MediaRules.alt(alt == null ? Map.of() : alt, limits.maxAltLength());
        if (translations.isEmpty() || !Set.of("IMAGE","VIDEO").contains(kind) || order < 0 || (primary && !kind.equals("IMAGE"))
                || (kind.equals("IMAGE") && row.purpose() != Purpose.PRODUCT_IMAGE) || (kind.equals("VIDEO") && row.purpose() != Purpose.PRODUCT_VIDEO)) throw MediaFailure.invalid();
        repository.markReady(upload, inspected, clock.instant()); UUID zoom=null;
        if (zoomUpload != null) { var zoomRow=owner(zoomUpload,actor); if (zoomRow.purpose()!=Purpose.PRODUCT_ZOOM || !zoomRow.productId().equals(product)) throw MediaFailure.invalid(); var zi=storage.inspect(zoomRow.key(),zoomRow.declaredType(),zoomRow.declaredSize()); repository.markReady(zoomUpload,zi,clock.instant()); zoom=zoomUpload; }
        repository.media(UUID.randomUUID(), product, kind, upload, zoom, order, primary, translations, clock.instant());
    }

    @Transactional public void finalizeAttachment(UUID upload, UUID actor, UUID product, UUID certificate, int order, boolean visible) {
        catalog.requireEditableProduct(product); var row=owner(upload,actor); if (!row.productId().equals(product) || !Objects.equals(row.certificateId(),certificate) || !row.purpose().certificate() || order<0) throw MediaFailure.conflict();
        if (repository.attachmentCount(certificate) >= limits.maxAttachments()) throw MediaFailure.tooLarge();
        var inspected=storage.inspect(row.key(),row.declaredType(),row.declaredSize()); if(row.expectedChecksum()!=null&&!row.expectedChecksum().equals(inspected.sha256()))throw MediaFailure.invalid(); repository.markReady(upload,inspected,clock.instant()); repository.attachment(UUID.randomUUID(),certificate,upload,order,visible,clock.instant());
    }
    public InputStream openPublic(UUID object) { var asset=repository.publicAsset(object).orElseThrow(MediaFailure::missing); return storage.open(asset.key()); }
    public MediaRepository.PublicAsset publicAsset(UUID object) { return repository.publicAsset(object).orElseThrow(MediaFailure::missing); }
    public List<Map<String,Object>> publicMedia(UUID product,String locale) {
        return repository.publicMedia(product,locale).stream().<Map<String,Object>>map(row -> {
            var result = new java.util.LinkedHashMap<String,Object>(row);
            Object object = row.get("object_id");
            result.put("url", "/api/v1/assets/" + object);
            result.remove("object_id");
            return result;
        }).toList();
    }
    public List<Map<String,Object>> publicCertificateAssets(UUID certificate) {
        return repository.publicCertificateAssets(certificate).stream().<Map<String,Object>>map(row -> {
            var result = new java.util.LinkedHashMap<String,Object>(row);
            result.put("url", "/api/v1/assets/" + row.get("object_id")); result.remove("object_id"); return result;
        }).toList();
    }
    public Map<UUID,Map<String,Object>> primaryMedia(List<UUID> products, String locale) { return repository.primaryMedia(products, locale); }
    @Transactional(readOnly = true) public List<Map<String,Object>> adminMedia(UUID product) { catalog.requireProduct(product); return repository.adminMedia(product); }
    @Transactional public void remove(UUID product, UUID media, UUID actor) {
        catalog.requireEditableProduct(product); var objects=repository.mediaObjects(media,product); if(objects.isEmpty()) throw MediaFailure.missing(); repository.removeMedia(media,product); objects.forEach(id -> repository.upload(id).ifPresent(row -> storage.delete(row.key())));
    }
    @Transactional public void reorder(UUID product, UUID actor, List<UUID> media) { catalog.requireEditableProduct(product); repository.reorder(product, media); }
    private MediaRepository.Upload owner(UUID id, UUID actor) { var row=repository.upload(id).orElseThrow(MediaFailure::missing); if(!row.createdBy().equals(actor))throw MediaFailure.missing(); return row; }
}
