/*
 * Copyright 2025 HM Revenue & Customs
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

package uk.gov.hmrc.disaregistration.controllers

import org.mongodb.scala.SingleObservableFuture
import play.api.http.Status.*
import play.api.libs.json.{JsValue, Json}
import play.api.libs.ws.WSResponse
import play.api.test.Helpers.await
import play.api.{Application, inject}
import uk.gov.hmrc.disaregistration.models.YesNoAnswer
import uk.gov.hmrc.disaregistration.models.YesNoAnswer.No
import uk.gov.hmrc.disaregistration.models.journeyData.EnrolmentStatus.Active
import uk.gov.hmrc.disaregistration.models.journeyData.GrsCompanyType
import uk.gov.hmrc.disaregistration.repositories.JourneyAnswersRepository
import uk.gov.hmrc.disaregistration.utils.BaseIntegrationSpec
import uk.gov.hmrc.mongo.MongoComponent
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import play.api.libs.ws.DefaultBodyWritables.writeableOf_String

class JourneyAnswersControllerISpec extends BaseIntegrationSpec {

  private val databaseName: String                    = "disa-registration-submission-test"
  private lazy val mongoUri: String                   = s"mongodb://127.0.0.1:27017/$databaseName"
  private lazy val mockMongoComponent: MongoComponent = MongoComponent(mongoUri)

  override lazy val app: Application = app(inject.bind[MongoComponent].toInstance(mockMongoComponent))
  val repo: JourneyAnswersRepository = app.injector.instanceOf[JourneyAnswersRepository]

  override def beforeEach(): Unit = {
    super.beforeEach()
    await(repo.collection.drop().toFuture())
  }

  override def afterAll(): Unit = {
    super.afterAll()
    await(repo.collection.drop().toFuture())
  }

  val journeyDataJson: String =
    s"""{
      |  "id": "$testGroupId",
      |  "organisationDetails": {
      |    "registeredToManageIsa": "no",
      |    "zRefNumber": "$testZRef",
      |    "fcaNumber": "6743765"
      |  },
      |  "lastUpdated": "2025-10-21T15:27:28.433131Z"
      |}""".stripMargin

  val organisationDetailsJson: String =
    s"""{
      |    "registeredToManageIsa": "no",
      |    "zRefNumber": "$testZRef",
      |    "fcaNumber": "6743765"
      |}""".stripMargin

  val body: JsValue = Json.parse(organisationDetailsJson)

  "GET /store/:testGroupId" should {

    "return 404 Not Found when journeyData does not exist" in {
      retrieveJourneyAnswersRequest(groupId = testGroupId).status shouldBe NOT_FOUND
    }

    "return 200 OK when journeyData exists" in {
      getOrCreateJourneyDataRequest()
      updateJourneyAnswersRequest(taskListJourney = "organisationDetails", body = body).status shouldBe NO_CONTENT
      val result = retrieveJourneyAnswersRequest(groupId = testGroupId)

      result.status                                                                   shouldBe OK
      (result.json \ "groupId").as[String]                                            shouldBe testGroupId
      (result.json \ "organisationDetails" \ "registeredToManageIsa").as[YesNoAnswer] shouldBe No
      (result.json \ "organisationDetails" \ "zRefNumber").as[String]                 shouldBe testZRef
      (result.json \ "organisationDetails" \ "fcaNumber").as[String]                  shouldBe "6743765"
    }

    "return 401 Unauthorized for an unauthorised request" in {
      stubAuthFail()
      val result = await(
        ws.url(s"http://localhost:$port/disa-registration/store/$testGroupId")
          .get()
      )

      result.status shouldBe UNAUTHORIZED
    }
  }

  "POST /store/:testGroupId/:taskListJourney" should {

    "return 204 NoContent when journeyData is successfully stored" in {
      getOrCreateJourneyDataRequest()
      updateJourneyAnswersRequest(taskListJourney = "organisationDetails", body = body).status shouldBe NO_CONTENT
    }

    "allow updating with a second journey model into the same document and retrieving combined data" in {
      getOrCreateJourneyDataRequest()

      val orgDetailsResult =
        updateJourneyAnswersRequest(
          taskListJourney = "organisationDetails",
          body = body
        )

      orgDetailsResult.status shouldBe NO_CONTENT
      val firstRetrieve = retrieveJourneyAnswersRequest()

      firstRetrieve.status                                                   shouldBe OK
      (firstRetrieve.json \ "organisationDetails" \ "zRefNumber").as[String] shouldBe testZRef
      (firstRetrieve.json \ "businessVerification").toOption                 shouldBe None

      val businessVerificationJson = Json.obj(
        "businessRegistrationPassed" -> true,
        "businessVerificationPassed" -> true,
        "companyType"                -> "limitedCompany"
      )

      val verificationResult =
        updateJourneyAnswersRequest(
          taskListJourney = "businessVerification",
          body = businessVerificationJson
        )
      verificationResult.status shouldBe NO_CONTENT

      val secondRetrieve = retrieveJourneyAnswersRequest()
      secondRetrieve.status shouldBe OK

      (secondRetrieve.json \ "organisationDetails" \ "fcaNumber").as[String]                    shouldBe "6743765"
      (secondRetrieve.json \ "businessVerification" \ "businessRegistrationPassed").as[Boolean] shouldBe true
      (secondRetrieve.json \ "businessVerification" \ "businessVerificationPassed").as[Boolean] shouldBe true
      (secondRetrieve.json \ "businessVerification" \ "companyType").as[String]                 shouldBe "limitedCompany"

      val stored = await(repo.findById(testGroupId)).get
      stored.businessVerification.flatMap(_.companyType) shouldBe Some(GrsCompanyType.LimitedCompany)
    }

    "return 400 BadRequest when taskListJourney is invalid" in {
      val result = updateJourneyAnswersRequest(
        taskListJourney = "nonExistentObject",
        body = body
      )

      result.status      shouldBe BAD_REQUEST
      result.body.toString should include("Invalid taskListJourney parameter")
    }

    "return 400 BadRequest when JSON is invalid for a valid taskListJourney" in {
      val invalidJson = Json.obj(
        "registeredToManageIsa" -> "not-a-boolean"
      )

      val result = updateJourneyAnswersRequest(
        taskListJourney = "organisationDetails",
        body = invalidJson
      )

      result.status      shouldBe BAD_REQUEST
      result.body.toString should include("Invalid JSON for taskListJourney")
    }

    "return 404 Not Found when journeyData does not exist" in {
      val result = updateJourneyAnswersRequest(
        taskListJourney = "organisationDetails",
        body = body
      ).status
      result shouldBe NOT_FOUND
    }

    "return 400 BadRequest when the request body is not valid JSON" in {
      getOrCreateJourneyDataRequest()
      stubAuth()

      val result = await(
        ws.url(s"http://localhost:$port/disa-registration/store/$testGroupId/organisationDetails")
          .withHttpHeaders(testHeaders :+ ("Content-Type" -> "application/json"): _*)
          .post("{not-valid-json")
      )

      result.status shouldBe BAD_REQUEST
    }

    "return 401 Unauthorized for an unauthorised request" in {
      stubAuthFail()

      val result = await(
        ws.url(s"http://localhost:$port/disa-registration/store/$testGroupId/organisationDetails")
          .post(body)
      )

      result.status shouldBe UNAUTHORIZED
    }
  }

  "PUT /journey/:groupId" should {

    "return 201 Created when user starts journey for the first time" in {
      val response = getOrCreateJourneyDataRequest(groupId = testGroupId)

      response.status                                           shouldBe CREATED
      (response.json \ "isNewEnrolmentJourney").as[Boolean]     shouldBe true
      (response.json \ "journeyData" \ "groupId").as[String]    shouldBe testGroupId
      (response.json \ "journeyData" \ "status").as[String]     shouldBe "Active"
      (response.json \ "journeyData" \ "formBundleId").toOption shouldBe None

      val expectedEnrolmentId = (response.json \ "journeyData" \ "enrolmentId").as[String]

      val stored = await(repo.findById(testGroupId)).get
      stored.groupId     shouldBe testGroupId
      stored.status      shouldBe Active
      stored.enrolmentId shouldBe expectedEnrolmentId
    }

    "return 200 OK when user has an existing Active enrolment" in {
      getOrCreateJourneyDataRequest(groupId = testGroupId).status shouldBe CREATED

      val response = getOrCreateJourneyDataRequest(groupId = testGroupId)

      response.status                                           shouldBe OK
      (response.json \ "isNewEnrolmentJourney").as[Boolean]     shouldBe false
      (response.json \ "journeyData" \ "groupId").as[String]    shouldBe testGroupId
      (response.json \ "journeyData" \ "status").as[String]     shouldBe "Active"
      (response.json \ "journeyData" \ "formBundleId").toOption shouldBe None

      val expectedEnrolmentId = (response.json \ "journeyData" \ "enrolmentId").as[String]

      val stored = await(repo.findById(testGroupId)).get
      stored.groupId     shouldBe testGroupId
      stored.status      shouldBe Active
      stored.enrolmentId shouldBe expectedEnrolmentId
    }

    "return 401 Unauthorized for an unauthorised request" in {
      stubAuthFail()

      val result = await(
        ws.url(s"http://localhost:$port/disa-registration/journey/$testGroupId")
          .put(Json.obj())
      )

      result.status shouldBe UNAUTHORIZED
    }
  }

  def updateJourneyAnswersRequest(
    groupId: String = testGroupId,
    taskListJourney: String,
    body: JsValue,
    headers: Seq[(String, String)] = testHeaders
  ): WSResponse = {
    stubAuth()
    await(
      ws.url(s"http://localhost:$port/disa-registration/store/$groupId/$taskListJourney")
        .withHttpHeaders(headers: _*)
        .post(body)
    )
  }

  def retrieveJourneyAnswersRequest(
    groupId: String = testGroupId,
    headers: Seq[(String, String)] = testHeaders
  ): WSResponse = {
    stubAuth()
    await(
      ws.url(s"http://localhost:$port/disa-registration/store/$groupId")
        .withHttpHeaders(headers: _*)
        .get()
    )
  }

  def getOrCreateJourneyDataRequest(
    groupId: String = testGroupId,
    headers: Seq[(String, String)] = testHeaders
  ): WSResponse = {
    stubAuth()
    await(
      ws.url(s"http://localhost:$port/disa-registration/journey/$groupId")
        .withHttpHeaders(headers: _*)
        .put(Json.obj())
    )
  }

}
