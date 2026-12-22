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

package uk.gov.hmrc.disaregistration.controllers

import play.api.http.Status.{BAD_REQUEST, NO_CONTENT}
import play.api.libs.json.{JsValue, Json}
import play.api.libs.ws.DefaultBodyWritables.writeableOf_String
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import play.api.libs.ws.WSResponse
import play.api.test.Helpers.await
import uk.gov.hmrc.disaregistration.models.taxenrolments.TaxEnrolmentCallbackState
import uk.gov.hmrc.disaregistration.utils.BaseIntegrationSpec

class TaxEnrolmentControllerISpec extends BaseIntegrationSpec {

  private val url             = s"http://localhost:$port/disa-registration/callback/subscriptions/$testFormBundleId"
  private val subscriptionUrl = s"http://localhost:1203/disa-registration/callback/subscriptions/$testFormBundleId"

  "POST /callback/subscriptions/:formBundleId" should {

    TaxEnrolmentCallbackState.values.foreach { state =>
      s"return 204 NoContent when a valid ${state.value} callback is received" in {
        val result = callbackRequest(
          Json.obj(
            "url"           -> subscriptionUrl,
            "state"         -> state.value,
            "errorResponse" -> "test error response"
          )
        )

        result.status shouldBe NO_CONTENT
      }
    }

    "return 204 NoContent when a valid callback is received without an errorResponse" in {
      val result = callbackRequest(Json.obj("url" -> subscriptionUrl, "state" -> "SUCCEEDED"))

      result.status shouldBe NO_CONTENT
    }

    "return 400 BadRequest when the request body is not JSON" in {
      val result = await(
        ws.url(url)
          .withHttpHeaders("Content-Type" -> "text/plain")
          .post("not json")
      )

      result.status      shouldBe BAD_REQUEST
      result.body.toString should include("Received tax enrolment callback with empty or non-JSON body")
    }

    "return 400 BadRequest when the callback state is invalid" in {
      val result = callbackRequest(Json.obj("url" -> subscriptionUrl, "state" -> "NOT_A_REAL_STATE"))

      result.status shouldBe BAD_REQUEST
    }

    "return 400 BadRequest when the callback url is missing" in {
      val result = callbackRequest(Json.obj("state" -> "SUCCEEDED"))

      result.status shouldBe BAD_REQUEST
    }
  }

  def callbackRequest(body: JsValue): WSResponse =
    await(
      ws.url(url)
        .post(body)
    )
}
