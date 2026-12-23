package com.nuvioyt.app.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class InnerTubeFeedClientTest {

    @Test
    fun parsesViewCountFromAccessibilityLabel() {
        val response = Json.parseToJsonElement(
            """
            {
              "videoRenderer": {
                "videoId": "abcdefghijk",
                "title": { "simpleText": "Recommended video" },
                "ownerText": { "simpleText": "Example channel" },
                "viewCountText": {
                  "accessibility": {
                    "accessibilityData": { "label": "1,234 views" }
                  }
                },
                "publishedTimeText": { "simpleText": "2 days ago" }
              }
            }
            """.trimIndent(),
        )

        val video = InnerTubeFeedClient.parseVideos(response).single()

        assertEquals(1_234L, video.views)
        assertEquals("2 days ago", video.uploadedText)
    }

    @Test
    fun parsesViewCountFromLockupAccessibilityMetadata() {
        val response = Json.parseToJsonElement(
            """
            {
              "lockupViewModel": {
                "contentId": "abcdefghijk",
                "metadata": {
                  "lockupMetadataViewModel": {
                    "title": { "content": "Recommended video" },
                    "metadata": {
                      "contentMetadataViewModel": {
                        "metadataRows": [
                          {
                            "metadataParts": [
                              { "text": { "content": "Example channel" } }
                            ]
                          },
                          {
                            "metadataParts": [
                              {
                                "text": {
                                  "accessibility": {
                                    "accessibilityData": { "label": "987K views" }
                                  }
                                }
                              },
                              { "text": { "content": "2 days ago" } }
                            ]
                          }
                        ]
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val video = InnerTubeFeedClient.parseVideos(response).single()

        assertEquals("Example channel", video.author)
        assertEquals(987_000L, video.views)
        assertEquals("2 days ago", video.uploadedText)
    }

    @Test
    fun parsesCompactLockupViewCountWithAccessibilityLabel() {
        val response = Json.parseToJsonElement(
            """
            {
              "lockupViewModel": {
                "contentId": "abcdefghijk",
                "metadata": {
                  "lockupMetadataViewModel": {
                    "title": { "content": "Recommended video" },
                    "metadata": {
                      "contentMetadataViewModel": {
                        "metadataRows": [
                          {
                            "metadataParts": [
                              { "text": { "content": "Example channel" } }
                            ]
                          },
                          {
                            "metadataParts": [
                              {
                                "text": {
                                  "content": "68K",
                                  "accessibilityLabel": "68 thousand views"
                                },
                                "leadingIcon": { "name": "PLAY_ARROW_OUTLINED" }
                              },
                              { "text": { "content": "11d ago" } }
                            ]
                          }
                        ]
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val video = InnerTubeFeedClient.parseVideos(response).single()

        assertEquals(68_000L, video.views)
        assertEquals("11d ago", video.uploadedText)
    }
}
