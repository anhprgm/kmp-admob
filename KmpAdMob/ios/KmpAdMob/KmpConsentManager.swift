// KmpAdMob – Consent (User Messaging Platform).
// This file imports only UserMessagingPlatform (UMP also has ConsentForm, ConsentStatus, FormError...).

import UIKit
import UserMessagingPlatform

final class KmpConsentManager: NSObject, KConsentManager {

    private var information: ConsentInformation { ConsentInformation.shared }

    var consentStatus: KConsentStatus {
        switch information.consentStatus {
        case .required: return .required
        case .notRequired: return .notRequired
        case .obtained: return .obtained
        default: return .unknown
        }
    }

    var canRequestAds: Bool { information.canRequestAds }

    var isConsentFormAvailable: Bool { information.formStatus == .available }

    var privacyOptionsRequirementStatus: KPrivacyOptionsRequirementStatus {
        switch information.privacyOptionsRequirementStatus {
        case .required: return .required
        case .notRequired: return .notRequired
        default: return .unknown
        }
    }

    /// iOS does not need `activity` for this step.
    func requestConsentInfoUpdate(
        parameters: KConsentRequestParameters,
        activity: UIViewController?,
        onSuccess: @escaping () -> Void,
        onFailure: @escaping (KFormError) -> Void
    ) {
        information.requestConsentInfoUpdate(with: parameters.toUmp()) { error in
            kmpOnMain {
                if let error = error {
                    onFailure(kmpFormError(error))
                } else {
                    onSuccess()
                }
            }
        }
    }

    func loadAndShowConsentFormIfRequired(
        activity: UIViewController?,
        onDismissed: @escaping (KFormError?) -> Void
    ) {
        ConsentForm.loadAndPresentIfRequired(from: activity ?? kmpTopViewController()) { error in
            kmpOnMain { onDismissed(error.map { kmpFormError($0) }) }
        }
    }

    func showPrivacyOptionsForm(
        activity: UIViewController?,
        onDismissed: @escaping (KFormError?) -> Void
    ) {
        ConsentForm.presentPrivacyOptionsForm(from: activity ?? kmpTopViewController()) { error in
            kmpOnMain { onDismissed(error.map { kmpFormError($0) }) }
        }
    }

    func loadConsentForm(
        onLoaded: @escaping (KConsentForm) -> Void,
        onFailure: @escaping (KFormError) -> Void
    ) {
        ConsentForm.load(with: { form, error in
            kmpOnMain {
                if let form = form {
                    onLoaded(KmpConsentForm(form))
                } else {
                    onFailure(kmpFormError(error))
                }
            }
        })
    }

    func reset() {
        information.reset()
    }
}

final class KmpConsentForm: NSObject, KConsentForm {

    /// UMP's underlying form.
    let form: ConsentForm

    init(_ form: ConsentForm) {
        self.form = form
        super.init()
    }

    func show(activity: UIViewController?, onDismissed: @escaping (KFormError?) -> Void) {
        form.present(from: activity ?? kmpTopViewController()) { error in
            kmpOnMain { onDismissed(error.map { kmpFormError($0) }) }
        }
    }
}

// MARK: - Conversions

extension KConsentRequestParameters {
    func toUmp() -> RequestParameters {
        let parameters = RequestParameters()
        parameters.isTaggedForUnderAgeOfConsent = tagForUnderAgeOfConsent
        parameters.consentSyncID = consentSyncId
        if let debug = debugSettings {
            let settings = DebugSettings()
            settings.testDeviceIdentifiers = debug.testDeviceHashedIds
            switch debug.debugGeography {
            case .disabled: settings.geography = .disabled
            case .eea: settings.geography = .EEA
            case .regulatedUsState: settings.geography = .regulatedUSState
            default: settings.geography = .other // OTHER and NOT_EEA (deprecated)
            }
            parameters.debugSettings = settings
        }
        return parameters
    }
}

/// UMP iOS error codes: request 1-4, form 5-9 (same UMPErrorDomain).
func kmpFormError(_ error: Error?) -> KFormError {
    guard let error = error as NSError? else {
        return KFormError(errorCode: -1, message: "Unknown error", reason: .unknown)
    }
    let reason: KFormErrorReason
    if error.domain == RequestError.errorDomain {
        switch error.code {
        case 1, 5: reason = .internalError
        case 2: reason = .invalidAppId
        case 3: reason = .networkError
        case 4: reason = .misconfiguration
        case 6: reason = .formAlreadyUsed
        case 7: reason = .formUnavailable
        case 8: reason = .timeout
        case 9: reason = .invalidViewController
        default: reason = .unknown
        }
    } else {
        reason = .unknown
    }
    return KFormError(
        errorCode: Int32(truncatingIfNeeded: error.code),
        message: error.localizedDescription,
        reason: reason
    )
}
