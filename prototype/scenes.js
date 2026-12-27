// Records are [asset, title, photographer, source, license].
const scenes = [
  ["mtn2","Alpine sunrise","Unknown","https://commons.wikimedia.org/wiki/File:Alps_Snow_Sunrise.jpg","CC0"],
  ["cityB8","Chicago lights","Mitul Shah","https://www.shopify.com/stock-photos/photos/chicago-city-lights-at-night","CC0"],
  ["sunsetB3","Bangkok sunset","Jessica Devnani","https://www.shopify.com/stock-photos/photos/bangkok-thailand-skyline","CC0"],
  ["mtn8","Cloud lake","Pixel.la","https://commons.wikimedia.org/wiki/File:Landscape-mountains-nature-lake_(24326735085).jpg","CC0"],
  ["nature0","First light","Peter Heeling","https://commons.wikimedia.org/wiki/File:Forest_sunrise.jpg","CC0"],
  ["city2","Toronto at dusk","Mitul Shah","https://www.shopify.com/stock-photos/photos/toronto-at-dusk","CC0"],
  ["sunsetB7","Volcano at twilight","Andrew Gosine","https://www.shopify.com/stock-photos/photos/sunset-over-mountain-lake","CC0"],
  ["mtn6","Lake Ingalls","Sergei Akulich","https://commons.wikimedia.org/wiki/File:Mountains_reflected_in_a_lake_(Unsplash).jpg","CC0"],
  ["sunsetB9","Arizona canyons","Brodie","https://www.shopify.com/stock-photos/photos/sunset-on-arizona-canyons","CC0"],
  ["cityB2","Lower Manhattan","Dan Gold","https://www.shopify.com/stock-photos/photos/new-york-night-skyline","CC0"],
  ["mtn5","Morning reflection","David Menke, USFWS","https://commons.wikimedia.org/wiki/File:Sunrise_at_lake_mountains_in_background_reflected_on_lake.jpg","Public domain"],
  ["mtn7","Norwegian valley","Pierre Bouillot","https://commons.wikimedia.org/wiki/File:Mountains_reflect_in_lake_(Unsplash).jpg","CC0"],
  ["sunsetB2","Sunlit shore","Brodie","https://www.shopify.com/stock-photos/photos/rocky-shore-sunset","CC0"],
  ["mtn9","Teton range","Z3lvs","https://commons.wikimedia.org/wiki/File:Road_toward_the_Teton_Range_in_the_morning%2C_Grand_Teton_National_Park.jpg","CC0"],
  ["cityB4","New York rooftops","Mitul Shah","https://www.shopify.com/stock-photos/photos/new-york-skyscrapers-at-dusk","CC0"],
  ["mtn1","Grand Teton","The People’s Internet","https://commons.wikimedia.org/wiki/File:Grand_Teton_National_Park_Mountains.jpg","CC0"],
  ["marina-bay","Marina Bay at night","sbmeaper1","https://commons.wikimedia.org/wiki/File:2017-01-02_Singapore_Marina_Bay_at_Night.jpg","CC0"],
  ["milky-way","Milky Way at dusk","Jacob W. Frank, NPS","https://commons.wikimedia.org/wiki/File:Milky_Way_and_starry_night_sky_%2826972689115%29.jpg","Public domain"],
  ["silhouette","Hills in silhouette","Velatrix","https://commons.wikimedia.org/wiki/File:Mountain_Silhouette.JPG","CC0"],
  ["tokyo","Tokyo neon","Brodie","https://www.shopify.com/stock-photos/photos/tokyo-at-night","CC0"],
  ["rocky-stars","Rocky Mountain stars","Jeremy M. White, NPS","https://commons.wikimedia.org/wiki/File:Milky_Way_Over_Rocky_Mountain_National_Park_%2826367177284%29.jpg","Public domain"],
  ["golden-gate","Golden Gate lights","Andrew Gosine","https://www.shopify.com/stock-photos/photos/city-goldengatebridge-sanfrancisco","CC0"],
  ["amber","Amber ridges","Pixel.la","https://commons.wikimedia.org/wiki/File:Mountains-sunset-clouds-silhouette_%2823958528099%29.jpg","CC0"],
  ["victoria","Victoria Harbour","Wilfredor","https://commons.wikimedia.org/wiki/File:Hong_Kong_Victoria_Harbour_03.jpg","CC0"],
  ["red-moon","Red moon","Brodie","https://www.shopify.com/stock-photos/photos/red-moon-and-stars","CC0"],
  ["toronto","Toronto reflections","Andrew Gosine","https://www.shopify.com/stock-photos/photos/city-lights-night-toronto","CC0"],
  ["joshua-tree","Joshua Tree at night","Joshua Tree National Park, NPS","https://commons.wikimedia.org/wiki/File:Stars_and_Milky_Way_above_a_Joshua_tree_%2853433928626%29.jpg","Public domain"],
  ["arches","Stars over Arches","Chris Wonderly, NPS","https://commons.wikimedia.org/wiki/File:Milky_Way_over_the_Garden_of_Eden_%28d3702c4c-1dd8-b71b-0b40-a2c1c60fb98c%29.jpg","Public domain"]
];
// Keep scene IDs stable for saved profiles. Each order loops independently.
const collections = {
  "night":{"title":"Nightfall","order":[16,17,18,19,20,21,22,23,24,25,26,1,27,9,6,2]},
  "cities":{"title":"City lights","order":[16,19,23,21,1,25,9]},
  "sky":{"title":"Night sky","order":[17,20,24,26,27]},
  "dusk":{"title":"Dusk & silhouettes","order":[18,6,22,27,2,26]},
  "uhd":{"title":"4K selects","order":[16,17,19,18,21,22,1,24,25,27,15,2,9,6]},
  "all":{"title":"All photos","order":[0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27]}
};
const sourceFor = index => '../scenes/' + scenes[index][0] + '.webp';
