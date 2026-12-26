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
  ["mtn1","Grand Teton","The People’s Internet","https://commons.wikimedia.org/wiki/File:Grand_Teton_National_Park_Mountains.jpg","CC0"]
];
const sourceFor = index => '../scenes/' + scenes[index][0] + '.webp';
