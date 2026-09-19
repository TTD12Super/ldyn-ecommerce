package com.ldyn.media.web;

import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.media.application.MediaService;
import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.domain.MediaRules.Purpose;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MediaController {
    private final MediaService service;
    public MediaController(MediaService service) { this.service=service; }
    @PostMapping("/admin/products/{product}/media/uploads")
    public MediaService.AuthorizedUpload authorize(@PathVariable UUID product, @RequestBody MediaRequest.Authorize request, @AuthenticationPrincipal CustomerPrincipal actor) {
        if(request==null||request.purpose()==null)throw MediaFailure.invalid();
        return service.authorize(product, request.certificateId(), actor.userId(), request.purpose(), request.contentType(), request.size(), request.filename(), request.checksumSha256());
    }
    @PutMapping(value="/admin/uploads/{upload}/content", consumes=MediaType.ALL_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upload(@PathVariable UUID upload, @AuthenticationPrincipal CustomerPrincipal actor, jakarta.servlet.http.HttpServletRequest request) throws java.io.IOException {
        service.put(upload, actor.userId(), request.getInputStream());
    }
    @PostMapping("/admin/products/{product}/media/uploads/{upload}/finalize")
    public MediaViewsResponse finalizeMedia(@PathVariable UUID product,@PathVariable UUID upload,@RequestBody MediaRequest.Finalize request,@AuthenticationPrincipal CustomerPrincipal actor) {
        service.finalizeUpload(upload,actor.userId(),product,request.kind(),request.sortOrder(),request.primary(),request.altText(),request.zoomUploadId()); return new MediaViewsResponse(upload);
    }
    @PostMapping("/admin/products/{product}/certificates/{certificate}/attachments/{upload}/finalize")
    public MediaViewsResponse finalizeAttachment(@PathVariable UUID product,@PathVariable UUID certificate,@PathVariable UUID upload,@RequestBody MediaRequest.AttachmentFinalize request,@AuthenticationPrincipal CustomerPrincipal actor) {
        service.finalizeAttachment(upload,actor.userId(),product,certificate,request.sortOrder(),request.publiclyVisible()); return new MediaViewsResponse(upload);
    }
    @GetMapping("/admin/products/{product}/media")
    public java.util.List<java.util.Map<String,Object>> list(@PathVariable UUID product) { return service.adminMedia(product); }
    @DeleteMapping("/admin/products/{product}/media/{media}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID product,@PathVariable UUID media,@AuthenticationPrincipal CustomerPrincipal actor) { service.remove(product,media,actor.userId()); }
    @PutMapping("/admin/products/{product}/media/order") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@PathVariable UUID product,@RequestBody java.util.List<UUID> media,@AuthenticationPrincipal CustomerPrincipal actor) { service.reorder(product,actor.userId(),media); }
    @GetMapping("/assets/{id}")
    public ResponseEntity<InputStreamResource> asset(@PathVariable UUID id) {
        var asset=service.publicAsset(id); InputStream stream=service.openPublic(id);
        var headers=new HttpHeaders(); headers.setContentType(MediaType.parseMediaType(asset.type())); headers.setContentLength(asset.size()); headers.set("X-Content-Type-Options","nosniff"); headers.setCacheControl(CacheControl.noStore());
        headers.setContentDisposition((asset.type().equals("application/pdf") ? ContentDisposition.attachment() : ContentDisposition.inline()).filename(asset.filename()).build());
        return new ResponseEntity<>(new InputStreamResource(stream),headers,HttpStatus.OK);
    }
    public record MediaViewsResponse(UUID id) { }
}
