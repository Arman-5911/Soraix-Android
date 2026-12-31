package com.example.data.remote

object AniListQueries {
    private const val MEDIA_CARD_FIELDS = """
        id
        idMal
        title {
          english
          romaji
          native
        }
        coverImage {
          extraLarge
          large
        }
        bannerImage
        averageScore
        popularity
        seasonYear
        startDate {
          year
        }
        season
        type
        format
        countryOfOrigin
        status
        episodes
        chapters
        volumes
        duration
        genres
        description(asHtml: false)
        nextAiringEpisode {
          episode
          airingAt
        }
    """

    val HOME_FEED_QUERY = """
        query HomeFeed {
          trending: Page(page: 1, perPage: 12) {
            media(type: ANIME, sort: TRENDING_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          movies: Page(page: 1, perPage: 12) {
            media(type: ANIME, format: MOVIE, sort: POPULARITY_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          airing: Page(page: 1, perPage: 12) {
            media(type: ANIME, status: RELEASING, sort: POPULARITY_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          upcoming: Page(page: 1, perPage: 12) {
            media(type: ANIME, status: NOT_YET_RELEASED, sort: POPULARITY_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          completed: Page(page: 1, perPage: 12) {
            media(type: ANIME, status: FINISHED, sort: POPULARITY_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          manga: Page(page: 1, perPage: 12) {
            media(type: MANGA, sort: TRENDING_DESC, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
          recommended: Page(page: 1, perPage: 12) {
            media(type: ANIME, sort: SCORE_DESC, popularity_greater: 30000, isAdult: false) {
              $MEDIA_CARD_FIELDS
            }
          }
        }
    """.trimIndent()

    val SEARCH_MEDIA_QUERY = """
        query SearchMedia(
          ${'$'}page: Int,
          ${'$'}perPage: Int,
          ${'$'}search: String,
          ${'$'}type: MediaType,
          ${'$'}format: MediaFormat,
          ${'$'}country: CountryCode,
          ${'$'}genre: String,
          ${'$'}sort: [MediaSort]
        ) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo {
              currentPage
              hasNextPage
            }
            media(
              search: ${'$'}search,
              type: ${'$'}type,
              format: ${'$'}format,
              countryOfOrigin: ${'$'}country,
              genre: ${'$'}genre,
              sort: ${'$'}sort,
              isAdult: false
            ) {
              $MEDIA_CARD_FIELDS
            }
          }
        }
    """.trimIndent()

    val MEDIA_DETAIL_QUERY = """
        query MediaDetail(${'$'}id: Int) {
          Media(id: ${'$'}id) {
            $MEDIA_CARD_FIELDS
            synonyms
            studios(isMain: true) {
              nodes {
                name
              }
            }
            staff(sort: RELEVANCE, perPage: 6) {
              edges {
                role
                node {
                  name {
                    full
                  }
                }
              }
            }
            relations {
              edges {
                relationType(version: 2)
                node {
                  $MEDIA_CARD_FIELDS
                }
              }
            }
            recommendations(sort: RATING_DESC, perPage: 10) {
              nodes {
                mediaRecommendation {
                  $MEDIA_CARD_FIELDS
                }
              }
            }
          }
        }
    """.trimIndent()

    val AIRING_SCHEDULE_QUERY = """
        query WeeklySchedule(${'$'}page: Int, ${'$'}start: Int, ${'$'}end: Int) {
          Page(page: ${'$'}page, perPage: 50) {
            pageInfo {
              currentPage
              hasNextPage
            }
            airingSchedules(airingAt_greater: ${'$'}start, airingAt_lesser: ${'$'}end, sort: TIME) {
              id
              episode
              airingAt
              media {
                $MEDIA_CARD_FIELDS
                isAdult
              }
            }
          }
        }
    """.trimIndent()
}
