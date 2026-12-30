package com.imtrinity94.hingetimes.data

/** The mini crossword's words, each with two clues, and a year of puzzles made from them. Written for this app. */
internal object CrosswordBank {
    /** WORD|first clue|second clue */
    val words: List<List<String>> by lazy { WORDS.trim().lines().map { it.trim().split('|') } }

    /** Six words for each puzzle: three across, then three down. Every word is two characters in base 36. */
    val puzzles: List<List<Int>> by lazy { PUZZLES.filterNot(Char::isWhitespace).chunked(12) { p -> p.toString().chunked(2) { it.toString().toInt(36) } } }

    private const val WORDS = """
PAPER|What today's news is printed on|Beaten by scissors
PRESS|It prints the news|Iron clothes
STORY|A tale, true or not|One floor of a building
HINGE|A door swings on it|It lets a phone fold
TIMES|Multiplied by|Part of this paper's name
PRINT|Put ink on paper|Not handwriting
MEDIA|Newspapers, radio and TV|The press and its friends
NOVEL|A long made-up story|New and unusual
EVENT|Something that happens|A concert or a race
EXTRA|More than is needed|Old cry of a news seller
ISSUE|One number of a magazine|A matter to discuss
FRONT|Opposite of back|Where the big news goes
SHEET|One piece of paper|It covers a mattress
SPORT|Tennis or hockey|The back pages cover it
COMIC|A funny strip|Someone who tells jokes
COVER|The outside of a book|Hide from view
ANGLE|Two lines meet at one|A way of telling a story
QUOTE|Someone's exact words|Repeat what was said
ESSAY|A short piece of writing|Homework for a student
PROOF|Evidence|A test copy before printing
PAGES|You turn these to read on|Leaves of a book
LIGHT|Not heavy|Switch it on in the dark
NIGHT|When owls are awake|It follows evening
TRAIN|It runs on rails|Teach a skill
RIVER|The Nile or the Ganges|It flows to the sea
OCEAN|The Pacific is one|Whales live in it
EAGLE|Bird with sharp sight|Two under par in golf
LEMON|Sour yellow fruit|Squeeze it into tea
TIGER|Big cat with stripes|India's national animal
PIANO|It has 88 keys|Played with both hands
OPERA|A play that is sung|Singing on a grand stage
EARTH|Our planet|Soil
HEART|It beats in your chest|Red suit in cards
STONE|Small piece of rock|A cherry has one
OLIVE|Fruit pressed for oil|A dull green
ONION|It can make you cry|Vegetable with layers
HOUSE|A place to live|Home for a family
MOUSE|A cat chases it|It moves the pointer
RADIO|News you can hear|It has stations
ROBOT|Machine that does tasks|A tin helper
SUGAR|It makes tea sweet|It comes from cane
SUNNY|Bright, as a day|Good weather for a picnic
TABLE|You eat at one|Rows and columns
TULIP|Dutch spring flower|Cup-shaped bloom
UNCLE|Your father's brother|An aunt's husband
WATER|You drink it|Ice when frozen
WHEAT|Grain made into flour|Bread starts with it
WORLD|The globe|Everyone lives in it
YOUTH|Time before adulthood|The young
ZEBRA|Striped animal|Kind of road crossing
APPLE|One a day, they say|Fruit in a pie
ARROW|It points the way|A bow shoots it
BEACH|Sand by the sea|Place for a sandcastle
BREAD|A baker makes it|Toast, before the toaster
BRICK|A wall has many|Block of baked clay
CHAIR|Seat with a back|Lead a meeting
CHESS|Game with two queens|Mate ends it
CLOUD|It may bring rain|Where files are kept online
COAST|Where land meets sea|Roll downhill without pedalling
CROWN|A king wears it|Top of the head
DANCE|Move to music|Waltz or tango
DREAM|A film in your sleep|A great hope
DRUMS|They keep the beat|Set played with sticks
EARLY|Before time|When the bird gets the worm
ELBOW|Joint in the arm|Bend between wrist and shoulder
FIELD|Farmer's land|Where cricket is played
FLAME|A candle has one|Tongue of fire
FLUTE|Wind instrument held sideways|Silver pipe in an orchestra
GLASS|It can be half full|A window is made of it
GLOBE|Round map|It spins on a desk
GRAPE|Fruit that becomes wine|One of a bunch
GREEN|Colour of grass|Go, at the lights
HONEY|Bees make it|Sweet spread
HORSE|Animal with a saddle|A knight in chess looks like one
HOTEL|Place with room keys|Travellers stay there
IVORY|Colour of old piano keys|Creamy white
JUICE|Drink squeezed from fruit|Orange in a glass
KNIFE|It cuts|Fork's partner
KOALA|Australian tree hugger|It lives on eucalyptus
MAPLE|Tree on Canada's flag|Syrup source
MANGO|The king of fruits|Summer fruit in India
METAL|Iron or gold|Loud kind of music
MONEY|Notes and coins|It is kept in a bank
NORTH|A compass points there|Top of a map
PANDA|It eats bamboo|Black and white bear
PEACH|Fruit with fuzzy skin|Soft pink-orange
PEARL|An oyster may hide one|Gem in a necklace
PLANE|It leaves from a gate|Carpenter's smoothing tool
PLANT|It needs sun and water|A fern or a cactus
QUEEN|Strongest piece in chess|Ruler of a hive
QUIET|Without noise|Library rule
RHYME|Cat and hat do|Poet's tool
SALAD|Dish of leaves|It is dressed but not hot
SCARF|It warms the neck|Knitted winter wear
SHARK|Fish with a famous fin|It never runs out of teeth
SLEEP|What a pillow is for|Eight hours of it is good
SMILE|Say cheese|Happy look
SNAIL|Slow animal with a shell|It carries its home
SNAKE|Reptile without legs|Ladder's partner in a game
SPICE|Pepper or cumin|It adds flavour
SPOON|Soup needs one|It stirs the tea
STEAM|It comes from a kettle|Power of old engines
STORM|Thunder and wind|Bad weather
SWEET|Like sugar|A toffee
SWING|Playground seat|A style of jazz
TOAST|Breakfast from a slot|Words before a drink
TOOTH|A dentist looks after it|Part of a comb
TORCH|Light for a power cut|The Olympic flame's holder
TOWER|Eiffel built one|A tall building
TRUTH|Opposite of a lie|What a witness must tell
WHALE|Largest animal of all|It sings under the sea
WHEEL|A car has four|It goes round
YEAST|It makes dough rise|Baker's helper
EIGHT|Legs on a spider|Two times four
IDEAS|Light bulbs over heads|A thinker has them
IGLOO|House of snow|Cold dome
OTTER|River animal that floats|It holds hands while it sleeps
ORBIT|The moon's path|Go round a planet
ENTER|Go in|Big key on a keyboard
ERROR|A mistake|A typo is one
ERASE|Rub out|What a rubber does
ROUTE|The way there|A map shows it
ROAST|Cook in an oven|Sunday dinner
RESET|Put back to zero|Start again
TREES|A forest has many|They give shade
NURSE|Helper in a hospital|Doctor's colleague
NOISE|Unwanted sound|It wakes the neighbours
CREEP|Move very slowly|Tiptoe along
STEEP|Hard to climb|Leave tea in the pot
SPEED|How fast|Its limit is on a sign
SPACE|Where rockets go|Longest key on a keyboard
SCENE|Part of a play|What a painter paints
SCORE|Goals so far|Written music
STAGE|Actors stand on it|One part of a journey
STAMP|It goes on a letter|A collector's small treasure
STAIR|One step of many|It leads up or down
SOLAR|Of the sun|Kind of roof panel
SAUCE|It goes on pasta|Ketchup is one
SMART|Clever|Kind of phone
REPLY|Answer|Button in an email
RADAR|It finds planes|The same read backwards
RELAY|Race with a baton|Pass it on
RIDER|One on a bike|One in the saddle
ROUND|Like a ball|One part of a boxing match
LUNCH|Midday meal|It fits in a box
LEVEL|Flat|One stage of a game
LEARN|Pick up a skill|What pupils do
LASER|Thin beam of light|Pointer in a lecture
LOCAL|From near here|Kind of news about your town
LUNAR|Of the moon|Kind of eclipse
MAGIC|Rabbits from hats|A wizard's work
MAYOR|Head of a town|One at the city hall
MOTOR|It drives a fan|An engine
MUSIC|Notes in order|What a band plays
MOTTO|A few words to live by|Words under a coat of arms
OASIS|Green spot in a desert|Camel's rest stop
ORGAN|Church instrument with pipes|The heart or a lung
ORDER|Tell the waiter|Neatness
OUTER|Not inner|Kind of space
PARTY|Cake and balloons|Group in politics
PHOTO|Picture from a camera|Snap
PILOT|One in the cockpit|First episode of a show
PLATE|Dinner is served on it|A car wears one at each end
POINT|What a finger can do|Sharp end of a pencil
PAINT|An artist's need|Coat for a wall
PIZZA|Round dish cut in slices|Naples gave it to the world
TEMPO|Speed of music|Beat
TITLE|Name of a book|Champion's prize
TOPIC|What a talk is about|Subject
TOTAL|Add it all up|The sum
TRAIL|Path through the woods|Follow it on foot
TASTE|One of the five senses|Try a little
TEACH|Give lessons|Work in a school
NINTH|After eighth|Beethoven's last symphony
NERVE|Courage|It carries feeling
NAVAL|Of ships|Kind of officer at sea
HABIT|Something you always do|Brushing your teeth is one
HUMAN|Like you and me|Not a robot
HAPPY|Glad|Word before birthday
DAILY|Every day|Like this paper
DIARY|Private book of days|Dear one
DELTA|Where a river spreads out|Letter after gamma
DONOR|One who gives|Blood bank visitor
ALARM|It wakes you up|Clock's loud job
ALBUM|Book of photos|Set of songs
ATLAS|Book of maps|He held up the sky
ACTOR|One on the stage|Player of parts
AROMA|Smell of coffee|Pleasant scent
AWARD|Oscar or Grammy|Prize
CABIN|Small house in the woods|Where plane passengers sit
CANAL|Venice has many|Suez or Panama
CAMEL|Ship of the desert|It may have two humps
CANOE|Boat with a paddle|Narrow river boat
CLOCK|It has hands but no arms|Tick, tock
CRISP|Like fresh toast|Thin slice of fried potato
ELECT|Choose by voting|Pick a mayor
EMPTY|With nothing in it|Like a drained cup
EQUAL|The same in size|Two parallel lines mean it
EPOCH|Long period of history|An age
RAPID|Very fast|Kind of chess
RANCH|Cowboy's workplace|Big cattle farm
RURAL|Of the countryside|Opposite of urban
SHELL|Turtle's home|Beach find
SHIRT|It has a collar and cuffs|Tie's background
TRACE|Copy through thin paper|A tiny amount
TRUST|Firm belief in someone|Rely on
"""

    private const val PUZZLES = """
04090x3g4a3m010g5f4i0q2v065p43291q560d082f3k0u4n4r551r5o3s0i2u35523l4c48161a3w301h3a4b0n3x4e2p152w572j3r231y4o53224s2g5b
3h3y5i4u120v00454q4h2c5l140p4t2s1z5k1l094f3j38500e1e3g1m271k0a3c0c363p5f0w4a2b4x562y0d082e2n0u4p0s3q0i4r1w3v0b351o1t4c4n
3e513f3w552x0y3s024b371r042j212z473n391p124d1h4m483r5a490n5l00584e0t2g3y431n40442s5k3k3a503l094f0k575f2f1x3u1m0q013j0g3g
2t0p4a2u08280s2p0i4r1w3x0d0l1o2k4c4n350u035i1z5o1f5p3w563z190z3s3o4b374u1j5g3n1k1e2j21063h4x3y3c2x2g5b4o534p00422y4h0t5k
0h3a2b2h380v14575f2q1x3e040g444q465m1l094f3j4e50270s43290k3b2u08523l0p484n554y4s170i131p123w1h4m0d365o5n0u4r0z3s0x4b374u
1f5p3y563z192v380v3o3a2z1j234i5e572j042c5d4o282m462t5a491z5b010g222d355m0h093h2h4e3c001w0c0k2f3f2k4c482u0l523r584m3u5312
0b081o1t0p4n431l45442s3w0d361y2w0u4r4b515l4d3s2p1m382b1n562z161a3y301h3a14575f3m1x3e2y4k5a4o0z222v0g013q0q3g001w0c0k4i3f
0h094u2h4e3c2t4c4a2u35281e453r552c3b044r444p495m123z435l1q4d0d0u4t2s0p4s0b560v1u382z19583a322x3y1j232f5e572j2y4j5a4o0z22
3f0m215k144n2n0g3g3u0q014b0n3v4e3q150a3c2v363p080e094h3j291m043t5f4r110c0d1s482t39300x0l522k4c3a2p423w3s58452q382b2s560v
131p123y1h4m3r235o5n572j2y055a4o0z220s4q0i4n1w3x010g4p2g355m0q0u035i1z3c3k0p093o082c3e3m043f533g0d1s3a3n3930290n4e4a2x45
0r563h42484u383q3l4b5o5j3w3z435l1q3y0k575f4i1x3u4n3s5g4r171r1k0g4p1m355m0a3c0c363p081e3e191f2g3a04120w2z060d4b1o2j4d153n
0r564u42483h272x0u4a2f090x4e2b2s380v0s58434q1w3w4n555g5o170i011y2n0k3c3k045h3l3g112k2t084p2v5f293o35455m4c3a1f3956571319
0p143n4b0q3h1j584m1m53121k4a425b092s3f515l3w3s4q21064u4x3y3c0d4e0v0x382z2n0u292u5f2e043t084r110c2k4c3a3o0l52304p1r4n193x
3g0g224s355m530n12565828465o4b4a1w1k3e513f3y552x2r572j3r233c2u5f2e3k0u290x382b2s4e0v2n3a503l094f043t084r112v0c0g013q0q3g
0z3s3o4b373h1458432p1w3w1p0l565135480b5f1o1t0p4n2o572j3r233c290n384a2x450x3a4f2n4e1r041e085o272v3k0g3g3u0q01001w0d0k0t3f
0w482b4x562z2u0i435m4b473h120v4u3y5i0a3c0c362q5f0e093s1k291j1457083p1x3e19583a322x3w001w2v0k4i3f383q2k4b4q5j010g4n2g353n
1m4e2b1n562z431l45442s3y3g2f3j4o3c3k2t0p4a2u5f281457082q1x3e383q154b0n3v3f1p123w3l4m530l5m550g292n4c093o352c0b560v1u4e2z
044p3b4n483s3g4i3j4o3c3k0s58434q1w3y382p154b0n3x0k57082f1x3u303l3a4r1a3w0e090d1k4a1m3o564f3q4e1r0a3c2v363m5f4b1y3h4c3r3n
3e3p043f533g0058380t2g3y1o35481p0m3a2n0u292u082e21064u4x3w3c0c562d3q092z0z3s0x4b373h2v364n5n5f4r3e2q043f533g0h3a2b2h4e0v
3y3z435l1q3w011y3k0k3c2n272x0u4a4i092u35455m4c480n38212y564u0c364n5n5f4r4b4q5j4e3q2k1457083m1x3e3f1p123y3l4m3g2f3j4o3c2n
1o0l56510m3a3k4c093o352c0058380t2g3w041e5f5o272v0p143n4b0q4u0k57084i1x3u4n2n0i4r3g5g3f515l3y3s4q1a560v323a2z21063h4x3w3c
0x352c3k4c09041e5f5o270c010u4e4g083r2p423y3s5845001w2v0k2f3f4r57034s2s3c2n561r3m3a4f3h3w5i4u120v2u5f523l0p481k0g4n1m353n
4b513y4d2k3r0d082e3k0u4p04090x3g4a3p011y2v0k3c0c3o564f3q381r00584e0t2g3w2r5f435m363a083f2j3b0i4n4b1y4u4c3r3n3g4i3j4o3c2n
0n38212y563h043t5f4r112v1x3a2b1z4e0v1458432p1w3y4b513w4d2k3r3e0d4q3f574p2u082e3k0u290c564s3u092z0a3c2v362q5f2x353n3g0g4n
1x3a2b1z380v4b5o5j4e3q3l2u08455m0p482y5f2p3g0u22011y0c0k3c2v3h120v4u3w5i0x352c2n4c093k381r3o3a4f554r5l56435m0s57085o1x3e
3b0i4n5f3f2j3l091r3n3a500c53013q3c040n4e212y564u2x355m3g0g4p2u080t3k0u4a14575f3p1x3e303l3a4r1a3y0d090v3n384s2s562z3u4e2b
041e085o270c010g5f2f0q2v4n3k0i4r3g5g00583a4i2g3w1w093h1z563m0a3c0c362q080d5f2e2n0u4p2s380v3o4e2b0x35523l4c3a532x1256584a
0d363c2o0u4r2u5f455m0p48010g082f0q0c04093s3g293r0x3a4f2n381r0n4e212y563h0d351o3l4c4n0s575f5o1x3e0u3q3n4b3c1e010g084i0q2v
272x384a2g3a1w094u1z562q4b5o5l4e3r5m2y082p3g0u220i575f3c3o344n2x454p0n3a1w094u1z563m383r5m4b5o5l0d363c2r0u4r010g082f0q2v
00583a4i2g3y0x564f3q4e1r2n0p093o5f2c0a3c0c363m083e0d5o3f574n2s562z3u382b00583a2f2g3w2u5f0t3k0u4a0a3c2v362q081w093h1z563p
3l4c3a3o35520d382b2s4e2z2n0u4a2u5f0t0i57083c0x343n564s3u090v4n3r3a4r2x3b0d5f2e3k0u4p010g084i0q0c0h094u2h383c00583a2f2g3y
2s560v3p4e2b0d5f1o3l0p4n0c0u292u084q04093o3g4a3m0x3a4f3k381r532x3w5658480p3r3n4b3c3h0g4i081e1y5f04093o3g4a2q0x35455m4c3a
0d4e2b2s382z532x3y565848080u225i5f4q0p3r3n4b3c4u3g4p3b4n3a3s2v562d3q092z2s4e0v3o382b010g5f2f0q0c2n0u4a2u080t1w093h1z562q
2v533g3u3c040x3a4f3k4e1r0c364n5n084r3n562d3q090v010u384g5f3r272x4e4a2g3a0i57083c3o341w094u1z563p2o5f435m363a0d081o3l0p4n
2v53013q3c040c0u292u5f4q2n4e1r3o3a4f2s560v3p382b2v364n5n084r04090x3g4a2q010g5f4i0q0c3k4e1r3o3a4f0h093h2h383c2u084q2v0u29
0i575f3c0x342s560v3m4e2b2o08435m363a0c384s0d092z2u5f4q2v0u292r08435m363a2q4e2b2s560v0c533g3u3c040g2f5f1e1y080d092z2v384s
2n561r3p3a4f0g4i5f1e1y080d090v3n4e4s0x564f3q381r3b583a3c3e3y
"""
}
