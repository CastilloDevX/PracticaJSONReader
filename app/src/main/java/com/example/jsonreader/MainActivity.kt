package com.example.jsonreader

import android.os.Bundle
import android.util.JsonReader
import android.util.JsonToken
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import java.io.InputStreamReader
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val pokemonRecyclerView: RecyclerView = findViewById(R.id.pokemonRecyclerView)

        pokemonRecyclerView.layoutManager = GridLayoutManager(this, 2)

        lifecycleScope.launch {
            val pokemonList = withContext(Dispatchers.IO) {
                leerPokemonDesdeJson()
            }

            pokemonRecyclerView.adapter = PokemonAdapter(pokemonList)
        }
    }

    private fun leerPokemonDesdeJson(): List<PokemonItem> {
        assets.open(JSON_FILE_NAME).use { inputStream ->
            JsonReader(InputStreamReader(inputStream)).use { reader ->
                val pokemonList = mutableListOf<PokemonItem>()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "pokemon" -> leerArregloPokemon(reader, pokemonList)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                return pokemonList
            }
        }
    }

    private fun leerArregloPokemon(reader: JsonReader, pokemonList: MutableList<PokemonItem>) {
        reader.beginArray()
        while (reader.hasNext()) {
            var nombre = ""
            var spriteUrl: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "name" -> nombre = reader.nextString()
                    "sprite" -> {
                        spriteUrl = if (reader.peek() == JsonToken.NULL) {
                            reader.nextNull()
                            null
                        } else {
                            reader.nextString()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            pokemonList.add(
                PokemonItem(
                    nombre = nombre.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase() else it.toString()
                    },
                    spriteUrl = spriteUrl
                )
            )
        }
        reader.endArray()
    }

    private inner class PokemonAdapter(
        private val pokemonList: List<PokemonItem>
    ) : RecyclerView.Adapter<PokemonAdapter.PokemonViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PokemonViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_pokemon, parent, false)
            return PokemonViewHolder(view)
        }

        override fun onBindViewHolder(holder: PokemonViewHolder, position: Int) {
            holder.bind(pokemonList[position])
        }

        override fun getItemCount(): Int = pokemonList.size

        inner class PokemonViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val nombreTextView: TextView = itemView.findViewById(R.id.nombreTextView)
            private val spriteImageView: ImageView = itemView.findViewById(R.id.spriteImageView)

            fun bind(item: PokemonItem) {
                nombreTextView.text = item.nombre
                resetSpriteSize()

                if (item.spriteUrl.isNullOrBlank()) {
                    spriteImageView.setImageResource(android.R.drawable.ic_menu_report_image)
                    return
                }

                Glide.with(itemView)
                    .asGif()
                    .load(item.spriteUrl)
                    .override(Target.SIZE_ORIGINAL)
                    .listener(object : RequestListener<GifDrawable> {
                        override fun onLoadFailed(
                            e: GlideException?,
                            model: Any?,
                            target: Target<GifDrawable>,
                            isFirstResource: Boolean
                        ): Boolean = false

                        override fun onResourceReady(
                            resource: GifDrawable,
                            model: Any,
                            target: Target<GifDrawable>?,
                            dataSource: DataSource,
                            isFirstResource: Boolean
                        ): Boolean {
                            scaleSpriteToNaturalSize(resource)
                            return false
                        }
                    })
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(spriteImageView)
            }

            private fun resetSpriteSize() {
                spriteImageView.layoutParams = spriteImageView.layoutParams.apply {
                    width = ViewGroup.LayoutParams.WRAP_CONTENT
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                }
            }

            private fun scaleSpriteToNaturalSize(resource: GifDrawable) {
                val naturalWidth = resource.intrinsicWidth
                val naturalHeight = resource.intrinsicHeight

                if (naturalWidth <= 0 || naturalHeight <= 0) return

                spriteImageView.layoutParams = spriteImageView.layoutParams.apply {
                    width = (naturalWidth * SPRITE_SCALE).roundToInt()
                    height = (naturalHeight * SPRITE_SCALE).roundToInt()
                }
            }
        }
    }

    private data class PokemonItem(
        val nombre: String,
        val spriteUrl: String?
    )

    companion object {
        private const val JSON_FILE_NAME = "pokeapi.json"
        private const val SPRITE_SCALE = 1.95f
    }
}
