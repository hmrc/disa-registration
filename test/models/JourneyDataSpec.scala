/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package models

import play.api.libs.json.{Format, JsValue, Json}
import uk.gov.hmrc.disaregistration.models.YesNoAnswer
import uk.gov.hmrc.disaregistration.models.journeyData.EnrolmentStatus.Active
import uk.gov.hmrc.disaregistration.models.journeyData._
import uk.gov.hmrc.disaregistration.models.journeyData.certificatesofauthority.CertificatesOfAuthorityYesNo.Yes
import uk.gov.hmrc.disaregistration.models.journeyData.certificatesofauthority.FcaArticles.Article14
import uk.gov.hmrc.disaregistration.models.journeyData.certificatesofauthority.{CertificatesOfAuthority, FinancialOrganisation}
import uk.gov.hmrc.disaregistration.models.journeyData.isaProducts.{InnovativeFinancialProduct, IsaProduct, IsaProducts}
import uk.gov.hmrc.disaregistration.models.journeyData.liaisonofficers.LiaisonOfficerCommunication.ByEmail
import uk.gov.hmrc.disaregistration.models.journeyData.liaisonofficers.{LiaisonOfficer, LiaisonOfficers}
import uk.gov.hmrc.disaregistration.models.journeyData.orgdetails.{AddAnotherAddress, LookupAddress, OrganisationDetails, SelectedCorrespondenceAddress}
import uk.gov.hmrc.disaregistration.models.journeyData.signatories.{Signatories, Signatory}
import uk.gov.hmrc.disaregistration.models.journeyData.thirdparty.{ThirdParty, ThirdPartyOrganisations}
import utils.JsonFormatSpec

class JourneyDataSpec extends JsonFormatSpec[JourneyData] {

  "JourneyData" should {
    "default status to Active and generate enrolmentId on construction" in {
      val jd = JourneyData(groupId = testGroupId, thirdPartyOrganisations = None)

      jd.groupId              shouldBe testGroupId
      jd.status               shouldBe Active
      jd.enrolmentId.nonEmpty shouldBe true
      jd.formBundleId         shouldBe None

      jd.businessVerification    shouldBe None
      jd.isaProducts             shouldBe None
      jd.organisationDetails     shouldBe None
      jd.organisationEmail       shouldBe None
      jd.certificatesOfAuthority shouldBe None
      jd.liaisonOfficers         shouldBe None
      jd.signatories             shouldBe None
      jd.thirdPartyOrganisations shouldBe None
      jd.lastUpdated             shouldBe None
    }
  }

  override val model: JourneyData =
    JourneyData(
      groupId = testGroupId,
      enrolmentId = testEnrolmentId,
      formBundleId = Some(testFormBundleId),
      status = EnrolmentStatus.Submitted,
      businessVerification = Some(
        BusinessVerification(
          Some(true),
          Some(true),
          None,
          registeredAddress = Some(
            RegisteredAddress(
              addressLine1 = Some("test line 1"),
              addressLine2 = Some("test line 2"),
              addressLine3 = Some("test line 3"),
              postCode = Some("PostCode")
            )
          ),
          Some(testString),
          Some(testString),
          Some(testString),
          Some(GrsCompanyType.LimitedCompany)
        )
      ),
      organisationDetails = Some(
        OrganisationDetails(
          registeredToManageIsa = Some(YesNoAnswer.Yes),
          zRefNumber = Some(testZRef),
          tradingUsingDifferentName = Some(YesNoAnswer.Yes),
          tradingName = Some(testString),
          fcaNumber = Some(testString),
          registeredAddressCorrespondence = Some(YesNoAnswer.Yes),
          correspondenceAddress = Some(
            CorrespondenceAddress(
              addressLine1 = Some("test line 1"),
              addressLine2 = Some("test line 2"),
              addressLine3 = Some("test line 3"),
              postCode = Some("PostCode"),
              town = Some("test town")
            )
          ),
          addAnotherAddress = Some(
            AddAnotherAddress(
              postcode = testString,
              filter = Some(testString),
              addresses = Seq(
                LookupAddress(
                  addressLine1 = Some(testString),
                  addressLine2 = Some(testString),
                  addressLine3 = Some(testString),
                  postCode = Some(testString),
                  uprn = None,
                  town = Some("test town")
                )
              ),
              selectedAddress = Some(SelectedCorrespondenceAddress.LookupAddress(0))
            )
          )
        )
      ),
      organisationEmail = Some(OrganisationEmail(Some("example@example.com"), Some(true))),
      isaProducts = Some(
        IsaProducts(
          Some(IsaProduct.values),
          Some(InnovativeFinancialProduct.values),
          Some(testString),
          Some(testString)
        )
      ),
      certificatesOfAuthority = Some(
        CertificatesOfAuthority(
          certificatesYesNo = Some(Yes),
          fcaArticles = Some(Seq(Article14)),
          financialOrganisation = Some(Seq(FinancialOrganisation.values.head))
        )
      ),
      liaisonOfficers = Some(
        LiaisonOfficers(
          Seq(LiaisonOfficer(testString, Some(testString), Some(testString), Set(ByEmail), Some(testString)))
        )
      ),
      signatories = Some(Signatories(Seq(Signatory(testString, Some(testString), Some(testString))))),
      thirdPartyOrganisations = Some(
        ThirdPartyOrganisations(
          Some(YesNoAnswer.Yes),
          Seq(
            ThirdParty(
              testString,
              Some(testString),
              Some(testString),
              Some(YesNoAnswer.Yes),
              Some(YesNoAnswer.Yes),
              Some("1")
            )
          ),
          Seq(testString, testString)
        )
      )
    )

  override val json: JsValue = Json.parse(
    s"""
       |{
       |  "groupId": "$testGroupId",
       |  "enrolmentId": "$testEnrolmentId",
       |  "formBundleId": "$testFormBundleId",
       |  "status": "Submitted",
       |  "businessVerification": { "businessRegistrationPassed": true, "businessVerificationPassed": true,
       |  "registeredAddress": {
        |      "addressLine1": "test line 1",
       |      "addressLine2": "test line 2",
       |      "addressLine3": "test line 3",
       |      "postCode": "PostCode"
       |    },
       |  "companyName": "$testString",
       |  "companyNumber": "$testString",
       |  "businessPartnerId": "$testString",
       |  "companyType": "limitedCompany"
       |  },
       |  "organisationDetails": {
       |    "registeredToManageIsa": "yes",
       |    "zRefNumber": "$testZRef",
       |    "tradingUsingDifferentName": "yes",
       |    "tradingName": "$testString",
       |    "fcaNumber": "$testString",
       |    "registeredAddressCorrespondence": "yes",
       |    "correspondenceAddress": {
       |      "addressLine1": "test line 1",
       |      "addressLine2": "test line 2",
        |      "addressLine3": "test line 3",
        |      "postCode": "PostCode",
        |      "town": "test town"
        |    },
         |  "addAnotherAddress":{"postcode":"test","filter":"test","addresses":[{"addressLine1":"test","addressLine2":"test","addressLine3":"test","postCode":"test","town":"test town"}],"selectedAddress":{"type":"lookup","index":0}}
       |  },
       |  "organisationEmail": {
       |    "organisationEmail": "example@example.com",
       |    "verified": true
       |  },
       |  "isaProducts": {
       |    "isaProducts": ["cashIsas","cashJuniorIsas","stocksAndSharesIsas","stocksAndSharesJuniorIsas","innovativeFinanceIsas"],
       |    "innovativeFinancialProducts": ["peerToPeerLoansAndHave36HPermissions","peerToPeerLoansUsingAPlatformWith36HPermissions","crowdfundedDebentures","longTermAssetFunds"],
       |    "p2pPlatform": "$testString",
       |    "p2pPlatformNumber": "$testString"
       |  },
       |  "certificatesOfAuthority": { "certificatesYesNo":"yes", "fcaArticles": ["article14"], "financialOrganisation":["europeanInstitution"]},
       |  "liaisonOfficers": {"liaisonOfficers":[{"id":"test","fullName":"test","phoneNumber":"test","communication":["byEmail"], "email":"test"} ]},
       |  "signatories": {"signatories":[{"id":"test","fullName":"test","jobTitle":"test"} ]},
       |  "thirdPartyOrganisations":{"managedByThirdParty":"yes","thirdParties":[{"id":"test","thirdPartyName":"test","thirdPartyFrn":"test","managingIsaReturns":"yes","usingInvestorFunds":"yes","investorFundsPercentage":"1"}],"connectedOrganisations":["test", "test"]}
       |}
       |""".stripMargin
  )

  override implicit val format: Format[JourneyData] = JourneyData.format

  "legacy correspondence addresses" should {
    "retain the old address line 3 value and ignore historical country fields" in {
      val legacy  = Json.parse(
        """{"addressLine1":"1 Example Street","addressLine3":"London","postCode":"AB1 2CD","uprn":"123","countryCode":"GB","country":"United Kingdom"}"""
      )
      val address = legacy.as[CorrespondenceAddress]

      address.addressLine3                            shouldBe Some("London")
      address.town                                    shouldBe None
      address.postCode                                shouldBe Some("AB1 2CD")
      address.uprn                                    shouldBe Some("123")
      (Json.toJson(address) \ "countryCode").toOption shouldBe None
      (Json.toJson(address) \ "country").toOption     shouldBe None
      Json.toJson(address).as[CorrespondenceAddress]  shouldBe address
    }

    "retain the old lookup line 3 value and ignore historical country fields" in {
      val legacy  = Json.parse(
        """{"addressLine1":"1 Example Street","addressLine3":"London","country":"United Kingdom","countryCode":"GB"}"""
      )
      val address = legacy.as[LookupAddress]

      address.addressLine3                            shouldBe Some("London")
      address.town                                    shouldBe None
      (Json.toJson(address) \ "countryCode").toOption shouldBe None
      (Json.toJson(address) \ "country").toOption     shouldBe None
      Json.toJson(address).as[LookupAddress]          shouldBe address
    }

    "roundtrip address lines and town without reinterpreting line 3" in {
      val json                  = Json.parse("""{"addressLine1":"1 Example Street","addressLine3":"London","town":"Exampletown"}""")
      val lookupAddress         = json.as[LookupAddress]
      val correspondenceAddress = json.as[CorrespondenceAddress]

      lookupAddress.addressLine1                                   shouldBe Some("1 Example Street")
      lookupAddress.addressLine3                                   shouldBe Some("London")
      lookupAddress.town                                           shouldBe Some("Exampletown")
      Json.toJson(lookupAddress).as[LookupAddress]                 shouldBe lookupAddress
      correspondenceAddress.addressLine1                           shouldBe Some("1 Example Street")
      correspondenceAddress.addressLine3                           shouldBe Some("London")
      correspondenceAddress.town                                   shouldBe Some("Exampletown")
      Json.toJson(correspondenceAddress).as[CorrespondenceAddress] shouldBe correspondenceAddress
    }
  }
}
