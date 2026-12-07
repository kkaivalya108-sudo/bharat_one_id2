package in.bharatoneid.identity.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.ui.Model;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import in.bharatoneid.identity.application.IdentityRegistrationService;
import in.bharatoneid.identity.application.KeycloakAccountProvisioner;
import jakarta.servlet.http.HttpSession;

@Controller
public class RegistrationPageController {
    private static final String PERSON_ID = "signup.personId";
    private static final String SLOT = "signup.fingerprintSlot";
    private static final String CHALLENGE = "signup.hardwareChallenge";
    private static final String FINGERPRINT_ENROLLED = "signup.fingerprintEnrolled";
    private static final String RFID_UID = "signup.rfidUid";
    private static final String COMPLETED_ID = "signup.completedOneId";

    private static final List<String> STATES = List.of("Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chhattisgarh", "Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal", "Andaman and Nicobar Islands", "Chandigarh", "Dadra and Nagar Haveli and Daman and Diu", "Delhi", "Jammu and Kashmir", "Ladakh", "Lakshadweep", "Puducherry");
    private static final List<String> LANGUAGES = List.of("Assamese", "Bengali", "Bodo", "Dogri", "English", "Gujarati", "Hindi", "Kannada", "Kashmiri", "Konkani", "Maithili", "Malayalam", "Manipuri", "Marathi", "Nepali", "Odia", "Punjabi", "Sanskrit", "Santali", "Sindhi", "Tamil", "Telugu", "Urdu", "Other");

    private final IdentityRegistrationService registrations;
    private final KeycloakAccountProvisioner keycloak;

    public RegistrationPageController(IdentityRegistrationService registrations,
            KeycloakAccountProvisioner keycloak) {
        this.registrations = registrations;
        this.keycloak = keycloak;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal OidcUser user) {
        // Keep the login form available to switch from one signed-in OneID to another.
        return "login";
    }

    @PostMapping("/login/continue")
    public String continueLogin(@RequestParam String oneIdNumber, HttpSession session) {
        if (!oneIdNumber.matches("(?i)BOI-[A-F0-9]{32}")) return "redirect:/login?invalidId";
        try {
            keycloak.disableLocalProfileVerification(oneIdNumber.toUpperCase());
        } catch (RuntimeException unavailable) {
            return "redirect:/login?profileSetupUnavailable";
        }
        session.setAttribute("oneid.login.expected", oneIdNumber.toUpperCase());
        return "redirect:/oauth2/authorization/keycloak?oneIdNumber=" + oneIdNumber.toUpperCase();
    }

    @GetMapping("/signup")
    public String signup(HttpSession session, Model model) {
        prepareSignupPage(session, model);
        if (!Boolean.TRUE.equals(session.getAttribute(FINGERPRINT_ENROLLED))
                || !(session.getAttribute(RFID_UID) instanceof String)) {
            return "redirect:/hardware-demo";
        }
        return "signup";
    }

    @GetMapping("/hardware-demo")
    public String hardwareDemo(HttpSession session, Model model) {
        prepareSignupPage(session, model);
        model.addAttribute("hardwareReady",
                Boolean.TRUE.equals(session.getAttribute(FINGERPRINT_ENROLLED))
                        && session.getAttribute(RFID_UID) instanceof String);
        return "hardware-demo";
    }

    private void prepareSignupPage(HttpSession session, Model model) {
        UUID personId = session.getAttribute(PERSON_ID) instanceof UUID existing ? existing : UUID.randomUUID();
        int slot = session.getAttribute(SLOT) instanceof Integer existing ? existing : 0;
        String challenge = session.getAttribute(CHALLENGE) instanceof String existingChallenge
                ? existingChallenge : UUID.randomUUID().toString();
        session.setAttribute(PERSON_ID, personId);
        session.setAttribute(SLOT, slot);
        session.setAttribute(CHALLENGE, challenge);
        model.addAttribute("fingerprintSlot", slot);
        model.addAttribute("hardwareChallenge", challenge);
        model.addAttribute("states", STATES);
        model.addAttribute("languages", LANGUAGES);
        model.addAttribute("fingerprintReady", Boolean.TRUE.equals(session.getAttribute(FINGERPRINT_ENROLLED)));
        model.addAttribute("cardReady", session.getAttribute(RFID_UID) instanceof String);
    }

    @PostMapping("/signup/hardware/record")
    @ResponseBody
    public Map<String, Object> recordSignupHardware(@RequestParam String challenge,
            @RequestParam String factor, @RequestParam String credential, HttpSession session) {
        Object expectedChallenge = session.getAttribute(CHALLENGE);
        if (!(expectedChallenge instanceof String value)
                || !MessageDigest.isEqual(value.getBytes(StandardCharsets.UTF_8), challenge.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This signup hardware session expired. Reload the signup page.");
        }
        if ("rfid".equals(factor) && IdentityRegistrationService.validRfidUid(credential)) {
            String digest = IdentityRegistrationService.digestForSignup(credential);
            if (!registrations.isRfidDigestAvailable(digest)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This RFID card is already paired with another Bharat OneID. Tap a different demo card.");
            }
            Object reservedSlot = session.getAttribute(SLOT);
            int slot;
            try {
                slot = reservedSlot instanceof Integer existingSlot && existingSlot > 0
                        ? existingSlot : registrations.nextFingerprintSlot();
            } catch (RuntimeException unavailable) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The demo fingerprint sensor has no available enrollment slots. Clear an unused sensor slot or use a fresh demo sensor.");
            }
            session.setAttribute(SLOT, slot);
            session.setAttribute(RFID_UID, digest);
            return Map.of("recorded", true, "fingerprintSlot", slot,
                    "message", "Demo card paired. Its UID is stored as a one-way digest.");
        }
        if ("fingerprint".equals(factor) && !(session.getAttribute(RFID_UID) instanceof String)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Register the RFID card first, then enroll the fingerprint.");
        }
        Object assignedSlot = session.getAttribute(SLOT);
        if ("fingerprint".equals(factor) && assignedSlot instanceof Integer slot
                && Integer.toString(slot).equals(credential)) {
            session.setAttribute(FINGERPRINT_ENROLLED, true);
            return Map.of("recorded", true, "message", "Fingerprint template is enrolled in the sensor at the assigned slot.");
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The card or fingerprint enrollment did not match the expected format.");
    }

    @PostMapping("/signup")
    public String createAccount(@RequestParam String displayName,
            @RequestParam String stateOrTerritory, @RequestParam String gender,
            @RequestParam String birthDate, @RequestParam(defaultValue = "") String demoPhone,
            @RequestParam String district, @RequestParam String preferredLanguage,
            @RequestParam String casteCategory, @RequestParam String religion,
            @RequestParam String annualHouseholdIncome, @RequestParam String password,
            @RequestParam String confirmPassword, HttpSession session, Model model) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("displayName", displayName);
        values.put("stateOrTerritory", stateOrTerritory);
        values.put("gender", gender);
        values.put("birthDate", birthDate);
        values.put("demoPhone", demoPhone);
        values.put("district", district);
        values.put("preferredLanguage", preferredLanguage);
        values.put("casteCategory", casteCategory);
        values.put("religion", religion);
        values.put("annualHouseholdIncome", annualHouseholdIncome);
        Object personValue = session.getAttribute(PERSON_ID);
        Object slotValue = session.getAttribute(SLOT);
        Object uidValue = session.getAttribute(RFID_UID);
        if (!(personValue instanceof UUID personId) || !(slotValue instanceof Integer slot) || slot < 1
                || !Boolean.TRUE.equals(session.getAttribute(FINGERPRINT_ENROLLED)) || !(uidValue instanceof String uid)) {
            return "redirect:/signup?hardwareRequired";
        }
        if (password.length() < 12 || password.length() > 128) {
            return renderSignup(session, model, values, "Choose a password between 12 and 128 characters.");
        }
        if (!MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8), confirmPassword.getBytes(StandardCharsets.UTF_8))) {
            return renderSignup(session, model, values, "The two passwords do not match.");
        }
        if (!Set.of("MALE", "FEMALE", "TRANSGENDER").contains(gender)
                || !STATES.contains(stateOrTerritory) || !LANGUAGES.contains(preferredLanguage)) {
            return renderSignup(session, model, values, "Choose a valid gender, state and mother tongue from the lists.");
        }
        try {
            String oneIdNumber = registrations.register(personId, slot, uid, displayName, stateOrTerritory, gender,
                    birthDate, demoPhone, district, preferredLanguage, casteCategory, religion,
                    annualHouseholdIncome, password);
            session.removeAttribute(PERSON_ID);
            session.removeAttribute(SLOT);
            session.removeAttribute(CHALLENGE);
            session.removeAttribute(FINGERPRINT_ENROLLED);
            session.removeAttribute(RFID_UID);
            session.setAttribute(COMPLETED_ID, oneIdNumber);
            return "redirect:/signup/complete";
        } catch (RuntimeException exception) {
            return renderSignup(session, model, values, safeRegistrationMessage(exception));
        }
    }

    private String renderSignup(HttpSession session, Model model, Map<String, String> values, String error) {
        model.addAttribute("signupError", error);
        model.addAttribute("formValues", values);
        prepareSignupPage(session, model);
        return "signup";
    }

    @GetMapping("/signup/complete")
    public String signupComplete(HttpSession session, Model model) {
        Object oneId = session.getAttribute(COMPLETED_ID);
        if (!(oneId instanceof String value)) return "redirect:/signup";
        model.addAttribute("oneIdNumber", value);
        session.removeAttribute(COMPLETED_ID);
        return "signup-complete";
    }

    private static String safeRegistrationMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) return "We could not create the account. Check the details and hardware, then try again.";
        if (message.contains("oneid_hardware_credentials") || message.contains("duplicate key")) {
            return "That card or sensor slot is already linked to another local account. Try another demo card or restart the local sensor setup.";
        }
        if (message.contains("identity provider") || message.contains("Keycloak") || message.contains("account registration")) {
            return "The local sign-in service could not create the account. Check that Keycloak is running, then try again.";
        }
        if (exception instanceof ResponseStatusException response && response.getStatusCode().is4xxClientError()) {
            return response.getReason() == null ? "Check the profile details and try again." : response.getReason();
        }
        return "We could not create the account from those details. Check every required field and try again.";
    }
}
