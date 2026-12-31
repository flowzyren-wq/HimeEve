package com.himeeve.app.paging

import retrofit2.Response

class PaginationFactory<Key, Item>(
    private val initialPage: Key,
    private val onLoadUpdated: (Boolean) -> Unit,
    private val onRequest: suspend (nextPage: Key) -> Response<Item>,
    private val getNextKey: suspend (Item) -> Key,
    private val onError: suspend (Throwable?) -> Unit,
    private val onSuccess: suspend (items: Item, newPage: Key) -> Unit,
) : Pagination<Key,Item> {
    private var currentKey = initialPage
    private var isMakingRequest = false

    override suspend fun loadNextPage() {
        if (isMakingRequest){
            return
        }
        isMakingRequest = true
        onLoadUpdated(true)
        try {
            val response = onRequest(currentKey)
            isMakingRequest = false
            val items = response.body()
            if (response.isSuccessful && items != null) {
                val nextKey = getNextKey(items) ?: currentKey
                currentKey = nextKey
                onSuccess(items, currentKey)
                onLoadUpdated(false)
            } else {
                onError(Throwable("Response error: ${response.code()}"))
                onLoadUpdated(false)
            }
        }catch (e:Exception){
            isMakingRequest = false
            onError(e)
            onLoadUpdated(false)
        }
    }

    override fun reset() {
        currentKey = initialPage
    }

}
