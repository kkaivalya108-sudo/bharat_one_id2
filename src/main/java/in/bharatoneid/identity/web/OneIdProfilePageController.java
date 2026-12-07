package in.bharatoneid.identity.web;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.IdentityRegistrationService;
import in.bharatoneid.identity.application.OneIdDocumentService;
import in.bharatoneid.identity.application.OneIdProfileService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;

@Controller
public class OneIdProfilePageController {
    private static final String HARDWARE_CHALLENGE = "oneid.hardware.edit.challenge";
    private static final String HARDWARE_EDIT_UNTIL = "oneid.hardware.edit.until";
    private static final String HARDWARE_EDIT_FACTOR = "oneid.hardware.edit.factor";
    private static final long HARDWARE_EDIT_WINDOW_MILLIS = 15 * 60 * 1000L;
    private static final String PAIR_CHALLENGE = "oneid.hardware.pair.challenge";
    private static final String PAIR_SLOT = "oneid.hardware.pair.slot";
    private static final String PAIR_FINGERPRINT = "oneid.hardware.pair.fingerprint";
    private static final String PAIR_RFID = "oneid.hardware.pair.rfid";

    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;
    private final OneIdDocumentService documents;
    private final IdentityRegistrationService registrations;

    public OneIdProfilePageController(IdentityAccountService accounts, OneIdProfileService profiles,
            OneIdDocumentService documents, IdentityRegistrationService registrations) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.documents = documents;
        this.registrations = registrations;
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal OidcUser user, Model model,
            @RequestParam(required = false) String hardwarePaired) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var profile = profiles.getOrCreate(person.getId());
        model.addAttribute("profile", profile);
        model.addAttribute("ageYears", profile.ageYears());
        model.addAttribute("documents", documents.list(person.getId()));
        model.addAttribute("hardwarePaired", registrations.hasHardwareForPerson(person.getId()));
        model.addAttribute("hardwarePairingSaved", hardwarePaired != null);
        return "profile";
    }

    @GetMapping("/profile/hardware")
    public String hardwareSetup(@RequestParam(defaultValue = "setup") String purpose,
            @AuthenticationPrincipal OidcUser user, HttpSession session, Model model) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        boolean alreadyPaired = registrations.hasHardwareForPerson(person.getId());
        // The old default setup page only displayed scans and never saved them.
        // Route direct visits into the real pair-or-edit flow instead.
        boolean editing = "edit".equals(purpose) || ("setup".equals(purpose) && alreadyPaired);
        boolean pairing = "pair".equals(purpose) || ("setup".equals(purpose) && !alreadyPaired);
        model.addAttribute("editing", editing);
        model.addAttribute("pairing", pairing);
        if (pairing) {
            if (alreadyPaired) {
                model.addAttribute("pairAlreadyExists", true);
            } else {
                int slot = session.getAttribute(PAIR_SLOT) instanceof Integer existing ? existing : 0;
                String challenge = session.getAttribute(PAIR_CHALLENGE) instanceof String existing
                        ? existing : UUID.randomUUID().toString();
                session.setAttribute(PAIR_CHALLENGE, challenge);
                model.addAttribute("fingerprintSlot", slot);
                model.addAttribute("hardwareChallenge", challenge);
                model.addAttribute("fingerprintReady", Boolean.TRUE.equals(session.getAttribute(PAIR_FINGERPRINT)));
                model.addAttribute("cardReady", session.getAttribute(PAIR_RFID) instanceof String);
            }
        }
        if (editing) {
            String challenge = UUID.randomUUID().toString();
            session.setAttribute(HARDWARE_CHALLENGE, challenge);
            model.addAttribute("hardwareChallenge", challenge);
        }
        return "hardware-setup";
    }

    @PostMapping("/profile/hardware/pair/record")
    @ResponseBody
    public Map<String, Object> recordPairingFactor(@RequestParam String factor,
            @RequestParam String credential, @RequestParam String challenge,
            @AuthenticationPrincipal OidcUser user, HttpSession session) {
        requirePairingChallenge(session, challenge);
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        if (registrations.hasHardwareForPerson(person.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This OneID already has hardware paired.");
        }
        if ("rfid".equals(factor) && IdentityRegistrationService.validRfidUid(credential)) {
            String digest = IdentityRegistrationService.digestForSignup(credential);
            if (!registrations.isRfidDigestAvailable(digest)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This card is already paired with another OneID. Tap a different demo card.");
            }
            Object reservedSlot = session.getAttribute(PAIR_SLOT);
            int slot;
            try {
                slot = reservedSlot instanceof Integer value && value > 0
                        ? value : registrations.nextFingerprintSlot();
            } catch (RuntimeException unavailable) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The demo fingerprint sensor has no available enrollment slots. Clear an unused sensor slot or use a fresh demo sensor.");
            }
            session.setAttribute(PAIR_SLOT, slot);
            session.setAttribute(PAIR_RFID, digest);
            return Map.of("recorded", true, "factor", factor, "fingerprintSlot", slot);
        }
        Object slot = session.getAttribute(PAIR_SLOT);
        if ("fingerprint".equals(factor) && !(session.getAttribute(PAIR_RFID) instanceof String)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store the RFID card first, then enroll the fingerprint.");
        }
        if ("fingerprint".equals(factor) && slot instanceof Integer assigned
                && Integer.toString(assigned).equals(credential)) {
            session.setAttribute(PAIR_FINGERPRINT, true);
            return Map.of("recorded", true, "factor", factor);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The sensor response did not match this pairing session.");
    }

    @PostMapping("/profile/hardware/pair")
    public String savePairing(@AuthenticationPrincipal OidcUser user, HttpSession session,
            RedirectAttributes redirectAttributes) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        Object slot = session.getAttribute(PAIR_SLOT);
        Object card = session.getAttribute(PAIR_RFID);
        if (!(slot instanceof Integer fingerprintSlot)
                || !Boolean.TRUE.equals(session.getAttribute(PAIR_FINGERPRINT))
                || !(card instanceof String digest)) {
            return "redirect:/profile/hardware?purpose=pair&incomplete";
        }
        try {
            registrations.pairExistingAccount(person.getId(), fingerprintSlot, digest);
            session.removeAttribute(PAIR_SLOT);
            session.removeAttribute(PAIR_CHALLENGE);
            session.removeAttribute(PAIR_FINGERPRINT);
            session.removeAttribute(PAIR_RFID);
            return "redirect:/profile?hardwarePaired";
        } catch (org.springframework.dao.DuplicateKeyException duplicate) {
            redirectAttributes.addAttribute("purpose", "pair");
            redirectAttributes.addAttribute("alreadyUsed", "true");
            return "redirect:/profile/hardware";
        }
    }

    private void requirePairingChallenge(HttpSession session, String challenge) {
        Object expected = session.getAttribute(PAIR_CHALLENGE);
        if (!(expected instanceof String value)
                || !MessageDigest.isEqual(value.getBytes(StandardCharsets.UTF_8), challenge.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Pairing session expired. Reload the pairing page.");
        }
    }

    @PostMapping("/profile/hardware/authorize")
    @ResponseBody
    public HardwareAuthorization authorizeHardwareEdit(@RequestParam String factor,
            @RequestParam String credential, @RequestParam String challenge,
            @AuthenticationPrincipal OidcUser user, HttpSession session) {
        if (!Set.of("rfid", "fingerprint").contains(factor)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported hardware factor.");
        }

        Object expected = session.getAttribute(HARDWARE_CHALLENGE);
        if (!(expected instanceof String expectedChallenge)
                || !MessageDigest.isEqual(expectedChallenge.getBytes(StandardCharsets.UTF_8),
                        challenge.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hardware check expired. Start again.");
        }

        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        if (!registrations.hasHardwareCredential(person.getId(), factor, credential)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That card or fingerprint is not paired with this OneID account.");
        }

        session.removeAttribute(HARDWARE_CHALLENGE);
        session.setAttribute(HARDWARE_EDIT_UNTIL, System.currentTimeMillis() + HARDWARE_EDIT_WINDOW_MILLIS);
        session.setAttribute(HARDWARE_EDIT_FACTOR, factor);
        return new HardwareAuthorization(true, "/profile/edit");
    }

    @GetMapping("/profile/edit")
    public String edit(@AuthenticationPrincipal OidcUser user, Model model,
            @RequestParam(required = false) String saved, HttpSession session) {
        if (!hasHardwareEditAccess(session)) return "redirect:/profile/hardware?purpose=edit";
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var profile = profiles.getOrCreate(person.getId());
        model.addAttribute("profile", profile);
        model.addAttribute("ageYears", profile.ageYears());
        model.addAttribute("documents", documents.list(person.getId()));
        model.addAttribute("states", List.of("Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chhattisgarh", "Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal", "Andaman and Nicobar Islands", "Chandigarh", "Dadra and Nagar Haveli and Daman and Diu", "Delhi", "Jammu and Kashmir", "Ladakh", "Lakshadweep", "Puducherry"));
        model.addAttribute("languages", List.of("Assamese", "Bengali", "Bodo", "Dogri", "English", "Gujarati", "Hindi", "Kannada", "Kashmiri", "Konkani", "Maithili", "Malayalam", "Manipuri", "Marathi", "Nepali", "Odia", "Punjabi", "Sanskrit", "Santali", "Sindhi", "Tamil", "Telugu", "Urdu", "Other"));
        model.addAttribute("saved", saved != null);
        return "profile-edit";
    }

    @PostMapping("/profile/edit")
    public String updateProfile(@AuthenticationPrincipal OidcUser user,
            @RequestParam String displayName,
            @RequestParam String stateOrTerritory,
            @RequestParam String gender,
            @RequestParam String birthDate,
            @RequestParam(defaultValue = "") String demoPhone,
            @RequestParam String district,
            @RequestParam String preferredLanguage,
            @RequestParam String casteCategory,
            @RequestParam String religion,
            @RequestParam String annualHouseholdIncome,
            HttpSession session) {
        if (!hasHardwareEditAccess(session)) return "redirect:/profile/hardware?purpose=edit";
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        profiles.update(person.getId(), displayName, stateOrTerritory, gender,
                birthDate, demoPhone, district, preferredLanguage,
                casteCategory, religion, annualHouseholdIncome);
        return "redirect:/profile/edit?saved";
    }

    @PostMapping("/profile/documents")
    public String upload(@AuthenticationPrincipal OidcUser user,
            @RequestParam String category, @RequestParam(defaultValue = "") String displayName,
            @RequestParam("image") MultipartFile image, HttpSession session) {
        if (!hasHardwareEditAccess(session)) return "redirect:/profile/hardware?purpose=edit";
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        documents.upload(person.getId(), category, displayName, image);
        return "redirect:/profile/edit#documents";
    }

    @GetMapping("/profile/documents/{id}/image")
    public ResponseEntity<byte[]> image(@AuthenticationPrincipal OidcUser user, @PathVariable UUID id) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var image = documents.image(person.getId(), id);
        if (image == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.mimeType()))
                .cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff")
                .body(image.bytes());
    }

    @PostMapping("/profile/documents/{id}/delete")
    public String delete(@AuthenticationPrincipal OidcUser user, @PathVariable UUID id, HttpSession session) {
        if (!hasHardwareEditAccess(session)) return "redirect:/profile/hardware?purpose=edit";
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        documents.delete(person.getId(), id);
        return "redirect:/profile/edit#documents";
    }

    private boolean hasHardwareEditAccess(HttpSession session) {
        Object expiry = session.getAttribute(HARDWARE_EDIT_UNTIL);
        if (expiry instanceof Long expiresAt && System.currentTimeMillis() < expiresAt) return true;
        session.removeAttribute(HARDWARE_EDIT_UNTIL);
        session.removeAttribute(HARDWARE_EDIT_FACTOR);
        return false;
    }

    public record HardwareAuthorization(boolean authorized, String redirectUrl) { }
}
