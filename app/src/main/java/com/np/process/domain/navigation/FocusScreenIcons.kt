package com.np.process.domain.navigation

data class FocusIconOption(
    val key: String,
    val label: String,
    val category: String,
    val keywords: String,
)

// State: state/screens-list.md#3-user-actions
object FocusScreenIconCatalog {
    const val DEFAULT_ICON_KEY = "folder"

    val allIcons: List<FocusIconOption> by lazy {
        listOf(RAW_CHUNK_1, RAW_CHUNK_2, RAW_CHUNK_3, RAW_CHUNK_4)
            .flatMap { chunk -> chunk.lineSequence().filter { it.isNotBlank() } }
            .map { line ->
                val parts = line.split('|', limit = 4)
                FocusIconOption(
                    key = parts[0],
                    label = parts[1],
                    category = parts[2],
                    keywords = parts[3],
                )
            }
    }

    private val iconsByKey: Map<String, FocusIconOption> by lazy {
        allIcons.associateBy { it.key }
    }

    fun findByKey(key: String): FocusIconOption? = iconsByKey[key]

    fun normalizeKey(key: String): String {
        val trimmed = key.trim()
        return if (iconsByKey.containsKey(trimmed)) trimmed else DEFAULT_ICON_KEY
    }

    fun search(query: String): List<FocusIconOption> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return allIcons
        return allIcons.filter { option ->
            option.label.lowercase().contains(needle) ||
                option.category.lowercase().contains(needle) ||
                option.keywords.lowercase().contains(needle) ||
                option.key.lowercase().contains(needle)
        }
    }
}

private const val RAW_CHUNK_1 =
    """
folder|Folder|General|folder project organize files
folder_open|Folder Open|General|folder open project directory
work_outline|Briefcase|Work|work job career office business project
business_center|Business Case|Work|business work corporate client
star|Star|General|star favorite priority top
bookmark|Bookmark|General|bookmark save read later
flag|Flag|General|flag milestone goal target
label|Label|General|label tag category
bolt|Bolt|General|bolt energy quick fast spark
rocket_launch|Rocket|General|rocket launch startup adventure ship
explore|Compass|General|explore compass adventure discover
lightbulb|Lightbulb|General|idea lightbulb brain spark
auto_awesome|Sparkles|General|sparkles magic highlight
category|Category|General|category shapes group
widgets|Widgets|General|widgets modules components
dashboard_customize|Customize|General|dashboard layout blocks
tune|Sliders|General|tune adjust settings preferences
home|Home|Life|home house family personal
code|Code|Tech|code programming software dev engineering
terminal|Terminal|Tech|terminal cli shell console code
developer_mode|Mobile Dev|Tech|android mobile app dev code
integration_instructions|Specs|Tech|integration code docs spec
data_object|JSON / Data|Tech|data json object code schema
schema|Schema|Tech|schema architecture diagram graph
bug_report|Bug|Tech|bug debug qa testing fix
build|Wrench|Tech|build tool wrench fix maintenance
construction|Construction|Tech|construction build diy project
handyman|Tools|Tech|tools handyman repair diy
engineering|Engineering|Tech|engineering hard hat build
hardware|Hardware|Tech|hardware chip electronics iot
memory|CPU / Chip|Tech|cpu memory chip hardware compute
storage|Database|Tech|storage database server
cloud|Cloud|Tech|cloud infra deploy backend
dns|Server|Tech|dns server infra network
api|API|Tech|api backend service endpoint
smart_toy|Robot / AI|Tech|ai robot bot automation ml
precision_manufacturing|Robotics|Tech|robotics automation factory
science|Science|Learning|science lab experiment research
biotech|Biotech|Learning|biotech biology lab microscope
assignment|Assignment|Work|assignment plan checklist task
checklist|Checklist|Work|checklist tasks todo
fact_check|Review|Work|review verify audit check
task_alt|Check Circle|Work|done complete task
event_note|Plan Note|Work|event schedule plan note
calendar_month|Calendar|Time|calendar month schedule dates
schedule|Clock|Time|clock time schedule hours
timer|Timer|Time|timer sprint focus pomodoro
hourglass_bottom|Hourglass|Time|hourglass duration wait time
edit_note|Write Note|Writing|write note draft journal
description|Document|Writing|document spec file essay
article|Article|Writing|article blog post writing
book|Book|Learning|book reading study
menu_book|Open Book|Learning|reading study textbook manual
auto_stories|Stories|Learning|stories novel reading
library_books|Library|Learning|library books collection
school|Graduation|Learning|school study course degree
psychology|Mind / Brain|Learning|psychology mind thinking learning
calculate|Math|Learning|math calculate numbers
translate|Language|Learning|language translate study
music_note|Music Note|Creative|music audio song instrument
headphones|Headphones|Creative|headphones podcast music listen
piano|Piano|Creative|piano keyboard music practice
graphic_eq|Audio Wave|Creative|audio sound mixing music
mic|Microphone|Creative|mic singing podcast voice
palette|Palette|Creative|palette art painting design color
brush|Brush|Creative|brush paint art draw
draw|Pen / Draw|Creative|draw sketch pencil art
color_lens|Color Lens|Creative|color design ui art
photo_camera|Camera|Creative|camera photography photo
movie|Film|Creative|movie cinema video editing
videocam|Video|Creative|video youtube recording
sports_esports|Gaming|Creative|game esports controller play
extension|Puzzle|Creative|puzzle game problem solving
casino|Dice|Creative|dice board game luck
toys|Craft / Toy|Creative|craft hobby play
theater_comedy|Drama|Creative|theater comedy acting
fitness_center|Weights|Fitness|gym weights strength workout
directions_run|Running|Fitness|run cardio marathon jogging
directions_bike|Cycling|Fitness|bike cycling ride
hiking|Hiking|Fitness|hiking trail mountain walk
pool|Swimming|Fitness|swim pool water
sports_basketball|Basketball|Fitness|basketball sport court
sports_soccer|Soccer|Fitness|soccer football sport
sports_tennis|Tennis|Fitness|tennis racket sport
self_improvement|Meditation|Wellness|meditation yoga calm mindfulness
spa|Wellness|Wellness|spa relax recovery health
favorite|Heart|Wellness|heart health love care
monitor_heart|Heart Rate|Wellness|cardio pulse health vitals
bedtime|Sleep|Wellness|sleep rest night recovery
restaurant|Dining|Food|food meal cooking nutrition
local_cafe|Coffee|Food|coffee cafe break tea
kitchen|Kitchen|Food|kitchen cooking prep
trending_up|Trending Up|Growth|growth progress chart stats
show_chart|Line Chart|Growth|chart metrics analytics
insights|Insights|Growth|insights analytics discovery
analytics|Analytics|Growth|analytics bar data
leaderboard|Leaderboard|Growth|rank progress goals
account_balance|Bank|Finance|bank finance wealth
savings|Savings|Finance|savings piggy bank money
payments|Payments|Finance|payments cash money budget
attach_money|Currency|Finance|money dollar income
shopping_bag|Shopping|Life|shopping errands buy
storefront|Business|Work|store shop side hustle
campaign|Megaphone|Work|marketing launch announce
public|Globe|World|globe world web internet
eco|Leaf|Nature|eco leaf plant garden
park|Tree|Nature|park tree outdoors nature
terrain|Mountain|Nature|mountain climb adventure goal
wb_sunny|Sun|Nature|sun morning day weather
nights_stay|Moon|Nature|moon night evening
local_fire_department|Fire|Symbols|fire streak intensity
water_drop|Water|Nature|water hydration drop
ac_unit|Snowflake|Nature|cold plunge ice
group|Group|People|team group people community
person|Person|People|person personal self
diversity_3|Community|People|community family team
handshake|Handshake|People|partnership deal networking
chat|Chat|People|chat message communication
forum|Forum|People|forum discussion talk
mail|Mail|People|email inbox outreach
call|Phone|People|call phone contact
flight|Flight|Travel|flight travel trip vacation
directions_car|Car|Travel|car drive commute
train|Train|Travel|train transit travel
map|Map|Travel|map navigation trip
place|Pin|Travel|place location travel
luggage|Luggage|Travel|luggage packing travel
celebration|Celebration|Life|celebration party event
cake|Birthday|Life|birthday cake occasion
volunteer_activism|Care|People|charity kindness volunteer
pets|Pets|Life|pets dog cat animal
diamond|Diamond|Symbols|diamond gem quality value
workspace_premium|Medal|Symbols|medal badge achievement
military_tech|Award|Symbols|award achievement rank
emoji_events|Trophy|Symbols|trophy win challenge
key|Key|Symbols|key access unlock secret
lock|Lock|Symbols|lock privacy security
shield|Shield|Symbols|shield defense protect
verified|Verified|Symbols|verified trust check
anchor|Anchor|Symbols|anchor stability grounding
balance|Balance|Symbols|balance justice equilibrium
cleaning_services|Clean / Tidy|Life|clean chores house tidy
inventory_2|Archive / Box|Work|box archive inventory
support_agent|Support|Work|support help client
podcasts|Podcast|Creative|podcast talk broadcast
10k|10k|Material|10k
10mp|10mp|Material|10mp
11mp|11mp|Material|11mp
123|123|Material|123
12mp|12mp|Material|12mp
13mp|13mp|Material|13mp
14mp|14mp|Material|14mp
15mp|15mp|Material|15mp
16mp|16mp|Material|16mp
17mp|17mp|Material|17mp
18_up_rating|18 Up Rating|Material|18 up rating
18mp|18mp|Material|18mp
19mp|19mp|Material|19mp
1k|1k|Material|1k
1k_plus|1k Plus|Material|1k plus
1x_mobiledata|1x Mobiledata|Material|1x mobiledata
20mp|20mp|Material|20mp
21mp|21mp|Material|21mp
22mp|22mp|Material|22mp
23mp|23mp|Material|23mp
24mp|24mp|Material|24mp
2k|2k|Material|2k
2k_plus|2k Plus|Material|2k plus
2mp|2mp|Material|2mp
30fps|30fps|Material|30fps
30fps_select|30fps Select|Material|30fps select
360|360|Material|360
3d_rotation|3d Rotation|Material|3d rotation
3g_mobiledata|3g Mobiledata|Material|3g mobiledata
3k|3k|Material|3k
3k_plus|3k Plus|Material|3k plus
3mp|3mp|Material|3mp
3p|3p|Material|3p
4g_mobiledata|4g Mobiledata|Material|4g mobiledata
4g_plus_mobiledata|4g Plus Mobiledata|Material|4g plus mobiledata
4k|4k|Material|4k
4k_plus|4k Plus|Material|4k plus
4mp|4mp|Material|4mp
5g|5g|Material|5g
5k|5k|Material|5k
5k_plus|5k Plus|Material|5k plus
5mp|5mp|Material|5mp
60fps|60fps|Material|60fps
60fps_select|60fps Select|Material|60fps select
6_ft_apart|6 Ft Apart|Material|6 ft apart
6k|6k|Material|6k
6k_plus|6k Plus|Material|6k plus
6mp|6mp|Material|6mp
7k|7k|Material|7k
7k_plus|7k Plus|Material|7k plus
7mp|7mp|Material|7mp
8k|8k|Material|8k
8k_plus|8k Plus|Material|8k plus
8mp|8mp|Material|8mp
9k|9k|Material|9k
9k_plus|9k Plus|Material|9k plus
9mp|9mp|Material|9mp
abc|Abc|Material|abc
access_alarm|Access Alarm|Material|access alarm
access_alarms|Access Alarms|Material|access alarms
access_time|Access Time|Material|access time
access_time_filled|Access Time Filled|Material|access time filled
accessibility|Accessibility|Material|accessibility
accessibility_new|Accessibility New|Material|accessibility new
accessible|Accessible|Material|accessible
accessible_forward|Accessible Forward|Material|accessible forward
account_balance_wallet|Account Balance Wallet|Material|account balance wallet
account_box|Account Box|Material|account box
account_circle|Account Circle|Material|account circle
account_tree|Account Tree|Material|account tree
ad_units|Ad Units|Material|ad units
adb|Adb|Material|adb
add|Add|Material|add
add_a_photo|Add A Photo|Material|add a photo
add_alarm|Add Alarm|Material|add alarm
add_alert|Add Alert|Material|add alert
add_box|Add Box|Material|add box
add_business|Add Business|Material|add business
add_card|Add Card|Material|add card
add_chart|Add Chart|Material|add chart
add_circle|Add Circle|Material|add circle
add_circle_outline|Add Circle Outline|Material|add circle outline
add_comment|Add Comment|Material|add comment
add_home|Add Home|Material|add home
add_home_work|Add Home Work|Material|add home work
add_ic_call|Add Ic Call|Material|add ic call
add_link|Add Link|Material|add link
add_location|Add Location|Material|add location
add_location_alt|Add Location Alt|Material|add location alt
add_moderator|Add Moderator|Material|add moderator
add_photo_alternate|Add Photo Alternate|Material|add photo alternate
add_reaction|Add Reaction|Material|add reaction
add_road|Add Road|Material|add road
add_shopping_cart|Add Shopping Cart|Material|add shopping cart
add_task|Add Task|Material|add task
add_to_drive|Add To Drive|Material|add to drive
add_to_home_screen|Add To Home Screen|Material|add to home screen
add_to_photos|Add To Photos|Material|add to photos
add_to_queue|Add To Queue|Material|add to queue
addchart|Addchart|Material|addchart
adf_scanner|Adf Scanner|Material|adf scanner
adjust|Adjust|Material|adjust
admin_panel_settings|Admin Panel Settings|Material|admin panel settings
ads_click|Ads Click|Material|ads click
agriculture|Agriculture|Material|agriculture
air|Air|Material|air
airline_seat_flat|Airline Seat Flat|Material|airline seat flat
airline_seat_flat_angled|Airline Seat Flat Angled|Material|airline seat flat angled
airline_seat_individual_suite|Airline Seat Individual Suite|Material|airline seat individual suite
airline_seat_legroom_extra|Airline Seat Legroom Extra|Material|airline seat legroom extra
airline_seat_legroom_normal|Airline Seat Legroom Normal|Material|airline seat legroom normal
airline_seat_legroom_reduced|Airline Seat Legroom Reduced|Material|airline seat legroom reduced
airline_seat_recline_extra|Airline Seat Recline Extra|Material|airline seat recline extra
airline_seat_recline_normal|Airline Seat Recline Normal|Material|airline seat recline normal
airline_stops|Airline Stops|Material|airline stops
airlines|Airlines|Material|airlines
airplane_ticket|Airplane Ticket|Material|airplane ticket
airplanemode_active|Airplanemode Active|Material|airplanemode active
airplanemode_inactive|Airplanemode Inactive|Material|airplanemode inactive
airplay|Airplay|Material|airplay
airport_shuttle|Airport Shuttle|Material|airport shuttle
alarm|Alarm|Material|alarm
alarm_add|Alarm Add|Material|alarm add
alarm_off|Alarm Off|Material|alarm off
alarm_on|Alarm On|Material|alarm on
album|Album|Material|album
align_horizontal_center|Align Horizontal Center|Material|align horizontal center
align_horizontal_left|Align Horizontal Left|Material|align horizontal left
align_horizontal_right|Align Horizontal Right|Material|align horizontal right
align_vertical_bottom|Align Vertical Bottom|Material|align vertical bottom
align_vertical_center|Align Vertical Center|Material|align vertical center
align_vertical_top|Align Vertical Top|Material|align vertical top
all_inbox|All Inbox|Material|all inbox
all_inclusive|All Inclusive|Material|all inclusive
all_out|All Out|Material|all out
alt_route|Alt Route|Material|alt route
alternate_email|Alternate Email|Material|alternate email
amp_stories|Amp Stories|Material|amp stories
android|Android|Material|android
animation|Animation|Material|animation
announcement|Announcement|Material|announcement
aod|Aod|Material|aod
apartment|Apartment|Material|apartment
app_blocking|App Blocking|Material|app blocking
app_registration|App Registration|Material|app registration
app_settings_alt|App Settings Alt|Material|app settings alt
app_shortcut|App Shortcut|Material|app shortcut
approval|Approval|Material|approval
apps|Apps|Material|apps
apps_outage|Apps Outage|Material|apps outage
architecture|Architecture|Material|architecture
archive|Archive|Material|archive
area_chart|Area Chart|Material|area chart
arrow_back|Arrow Back|Material|arrow back
arrow_back_ios|Arrow Back Ios|Material|arrow back ios
arrow_back_ios_new|Arrow Back Ios New|Material|arrow back ios new
arrow_circle_down|Arrow Circle Down|Material|arrow circle down
arrow_circle_left|Arrow Circle Left|Material|arrow circle left
arrow_circle_right|Arrow Circle Right|Material|arrow circle right
arrow_circle_up|Arrow Circle Up|Material|arrow circle up
arrow_downward|Arrow Downward|Material|arrow downward
arrow_drop_down|Arrow Drop Down|Material|arrow drop down
arrow_drop_down_circle|Arrow Drop Down Circle|Material|arrow drop down circle
arrow_drop_up|Arrow Drop Up|Material|arrow drop up
arrow_forward|Arrow Forward|Material|arrow forward
arrow_forward_ios|Arrow Forward Ios|Material|arrow forward ios
arrow_left|Arrow Left|Material|arrow left
arrow_outward|Arrow Outward|Material|arrow outward
arrow_right|Arrow Right|Material|arrow right
arrow_right_alt|Arrow Right Alt|Material|arrow right alt
arrow_upward|Arrow Upward|Material|arrow upward
art_track|Art Track|Material|art track
aspect_ratio|Aspect Ratio|Material|aspect ratio
assessment|Assessment|Material|assessment
assignment_ind|Assignment Ind|Material|assignment ind
assignment_late|Assignment Late|Material|assignment late
assignment_return|Assignment Return|Material|assignment return
assignment_returned|Assignment Returned|Material|assignment returned
assignment_turned_in|Assignment Turned In|Material|assignment turned in
assist_walker|Assist Walker|Material|assist walker
assistant|Assistant|Material|assistant
assistant_direction|Assistant Direction|Material|assistant direction
assistant_photo|Assistant Photo|Material|assistant photo
assured_workload|Assured Workload|Material|assured workload
atm|Atm|Material|atm
attach_email|Attach Email|Material|attach email
attach_file|Attach File|Material|attach file
attachment|Attachment|Material|attachment
attractions|Attractions|Material|attractions
attribution|Attribution|Material|attribution
audio_file|Audio File|Material|audio file
audiotrack|Audiotrack|Material|audiotrack
auto_awesome_mosaic|Auto Awesome Mosaic|Material|auto awesome mosaic
auto_awesome_motion|Auto Awesome Motion|Material|auto awesome motion
auto_delete|Auto Delete|Material|auto delete
auto_fix_high|Auto Fix High|Material|auto fix high
auto_fix_normal|Auto Fix Normal|Material|auto fix normal
auto_fix_off|Auto Fix Off|Material|auto fix off
auto_graph|Auto Graph|Material|auto graph
auto_mode|Auto Mode|Material|auto mode
autofps_select|Autofps Select|Material|autofps select
autorenew|Autorenew|Material|autorenew
av_timer|Av Timer|Material|av timer
baby_changing_station|Baby Changing Station|Material|baby changing station
back_hand|Back Hand|Material|back hand
backpack|Backpack|Material|backpack
backspace|Backspace|Material|backspace
backup|Backup|Material|backup
backup_table|Backup Table|Material|backup table
badge|Badge|Material|badge
bakery_dining|Bakery Dining|Material|bakery dining
balcony|Balcony|Material|balcony
ballot|Ballot|Material|ballot
bar_chart|Bar Chart|Material|bar chart
batch_prediction|Batch Prediction|Material|batch prediction
bathroom|Bathroom|Material|bathroom
bathtub|Bathtub|Material|bathtub
battery_0_bar|Battery 0 Bar|Material|battery 0 bar
battery_1_bar|Battery 1 Bar|Material|battery 1 bar
battery_2_bar|Battery 2 Bar|Material|battery 2 bar
battery_3_bar|Battery 3 Bar|Material|battery 3 bar
battery_4_bar|Battery 4 Bar|Material|battery 4 bar
battery_5_bar|Battery 5 Bar|Material|battery 5 bar
battery_6_bar|Battery 6 Bar|Material|battery 6 bar
battery_alert|Battery Alert|Material|battery alert
battery_charging_full|Battery Charging Full|Material|battery charging full
battery_full|Battery Full|Material|battery full
battery_saver|Battery Saver|Material|battery saver
battery_std|Battery Std|Material|battery std
battery_unknown|Battery Unknown|Material|battery unknown
beach_access|Beach Access|Material|beach access
bed|Bed|Material|bed
bedroom_baby|Bedroom Baby|Material|bedroom baby
bedroom_child|Bedroom Child|Material|bedroom child
bedroom_parent|Bedroom Parent|Material|bedroom parent
bedtime_off|Bedtime Off|Material|bedtime off
beenhere|Beenhere|Material|beenhere
bento|Bento|Material|bento
bike_scooter|Bike Scooter|Material|bike scooter
blender|Blender|Material|blender
blind|Blind|Material|blind
blinds|Blinds|Material|blinds
blinds_closed|Blinds Closed|Material|blinds closed
block|Block|Material|block
bloodtype|Bloodtype|Material|bloodtype
bluetooth|Bluetooth|Material|bluetooth
bluetooth_audio|Bluetooth Audio|Material|bluetooth audio
bluetooth_connected|Bluetooth Connected|Material|bluetooth connected
bluetooth_disabled|Bluetooth Disabled|Material|bluetooth disabled
bluetooth_drive|Bluetooth Drive|Material|bluetooth drive
bluetooth_searching|Bluetooth Searching|Material|bluetooth searching
blur_circular|Blur Circular|Material|blur circular
blur_linear|Blur Linear|Material|blur linear
blur_off|Blur Off|Material|blur off
blur_on|Blur On|Material|blur on
book_online|Book Online|Material|book online
bookmark_add|Bookmark Add|Material|bookmark add
bookmark_added|Bookmark Added|Material|bookmark added
bookmark_border|Bookmark Border|Material|bookmark border
bookmark_remove|Bookmark Remove|Material|bookmark remove
bookmarks|Bookmarks|Material|bookmarks
border_all|Border All|Material|border all
border_bottom|Border Bottom|Material|border bottom
border_clear|Border Clear|Material|border clear
border_color|Border Color|Material|border color
border_horizontal|Border Horizontal|Material|border horizontal
border_inner|Border Inner|Material|border inner
border_left|Border Left|Material|border left
border_outer|Border Outer|Material|border outer
border_right|Border Right|Material|border right
border_style|Border Style|Material|border style
border_top|Border Top|Material|border top
border_vertical|Border Vertical|Material|border vertical
boy|Boy|Material|boy
branding_watermark|Branding Watermark|Material|branding watermark
breakfast_dining|Breakfast Dining|Material|breakfast dining
brightness_1|Brightness 1|Material|brightness 1
brightness_2|Brightness 2|Material|brightness 2
brightness_3|Brightness 3|Material|brightness 3
brightness_4|Brightness 4|Material|brightness 4
brightness_5|Brightness 5|Material|brightness 5
brightness_6|Brightness 6|Material|brightness 6
brightness_7|Brightness 7|Material|brightness 7
brightness_auto|Brightness Auto|Material|brightness auto
brightness_high|Brightness High|Material|brightness high
brightness_low|Brightness Low|Material|brightness low
brightness_medium|Brightness Medium|Material|brightness medium
broadcast_on_home|Broadcast On Home|Material|broadcast on home
broadcast_on_personal|Broadcast On Personal|Material|broadcast on personal
broken_image|Broken Image|Material|broken image
browse_gallery|Browse Gallery|Material|browse gallery
browser_not_supported|Browser Not Supported|Material|browser not supported
browser_updated|Browser Updated|Material|browser updated
brunch_dining|Brunch Dining|Material|brunch dining
bubble_chart|Bubble Chart|Material|bubble chart
build_circle|Build Circle|Material|build circle
bungalow|Bungalow|Material|bungalow
burst_mode|Burst Mode|Material|burst mode
bus_alert|Bus Alert|Material|bus alert
business|Business|Material|business
cabin|Cabin|Material|cabin
cable|Cable|Material|cable
cached|Cached|Material|cached
calendar_today|Calendar Today|Material|calendar today
calendar_view_day|Calendar View Day|Material|calendar view day
calendar_view_month|Calendar View Month|Material|calendar view month
calendar_view_week|Calendar View Week|Material|calendar view week
call_end|Call End|Material|call end
call_made|Call Made|Material|call made
call_merge|Call Merge|Material|call merge
call_missed|Call Missed|Material|call missed
call_missed_outgoing|Call Missed Outgoing|Material|call missed outgoing
call_received|Call Received|Material|call received
call_split|Call Split|Material|call split
call_to_action|Call To Action|Material|call to action
camera|Camera|Material|camera
camera_alt|Camera Alt|Material|camera alt
camera_enhance|Camera Enhance|Material|camera enhance
camera_front|Camera Front|Material|camera front
camera_indoor|Camera Indoor|Material|camera indoor
camera_outdoor|Camera Outdoor|Material|camera outdoor
camera_rear|Camera Rear|Material|camera rear
camera_roll|Camera Roll|Material|camera roll
cameraswitch|Cameraswitch|Material|cameraswitch
cancel|Cancel|Material|cancel
cancel_presentation|Cancel Presentation|Material|cancel presentation
cancel_schedule_send|Cancel Schedule Send|Material|cancel schedule send
candlestick_chart|Candlestick Chart|Material|candlestick chart
car_crash|Car Crash|Material|car crash
car_rental|Car Rental|Material|car rental
car_repair|Car Repair|Material|car repair
card_giftcard|Card Giftcard|Material|card giftcard
card_membership|Card Membership|Material|card membership
card_travel|Card Travel|Material|card travel
carpenter|Carpenter|Material|carpenter
cases|Cases|Material|cases
cast|Cast|Material|cast
cast_connected|Cast Connected|Material|cast connected
cast_for_education|Cast For Education|Material|cast for education
castle|Castle|Material|castle
catching_pokemon|Catching Pokemon|Material|catching pokemon
cell_tower|Cell Tower|Material|cell tower
cell_wifi|Cell Wifi|Material|cell wifi
center_focus_strong|Center Focus Strong|Material|center focus strong
center_focus_weak|Center Focus Weak|Material|center focus weak
chair|Chair|Material|chair
chair_alt|Chair Alt|Material|chair alt
chalet|Chalet|Material|chalet
change_circle|Change Circle|Material|change circle
change_history|Change History|Material|change history
charging_station|Charging Station|Material|charging station
chat_bubble|Chat Bubble|Material|chat bubble
chat_bubble_outline|Chat Bubble Outline|Material|chat bubble outline
check|Check|Material|check
check_box|Check Box|Material|check box
check_box_outline_blank|Check Box Outline Blank|Material|check box outline blank
check_circle|Check Circle|Material|check circle
check_circle_outline|Check Circle Outline|Material|check circle outline
checklist_rtl|Checklist Rtl|Material|checklist rtl
checkroom|Checkroom|Material|checkroom
chevron_left|Chevron Left|Material|chevron left
chevron_right|Chevron Right|Material|chevron right
child_care|Child Care|Material|child care
child_friendly|Child Friendly|Material|child friendly
chrome_reader_mode|Chrome Reader Mode|Material|chrome reader mode
church|Church|Material|church
circle|Circle|Material|circle
circle_notifications|Circle Notifications|Material|circle notifications
class|Class|Material|class
clean_hands|Clean Hands|Material|clean hands
clear|Clear|Material|clear
clear_all|Clear All|Material|clear all
close|Close|Material|close
close_fullscreen|Close Fullscreen|Material|close fullscreen
closed_caption|Closed Caption|Material|closed caption
closed_caption_disabled|Closed Caption Disabled|Material|closed caption disabled
closed_caption_off|Closed Caption Off|Material|closed caption off
cloud_circle|Cloud Circle|Material|cloud circle
cloud_done|Cloud Done|Material|cloud done
cloud_download|Cloud Download|Material|cloud download
cloud_off|Cloud Off|Material|cloud off
cloud_queue|Cloud Queue|Material|cloud queue
cloud_sync|Cloud Sync|Material|cloud sync
cloud_upload|Cloud Upload|Material|cloud upload
co_2|Co 2|Material|co 2
co_present|Co Present|Material|co present
code_off|Code Off|Material|code off
coffee|Coffee|Material|coffee
coffee_maker|Coffee Maker|Material|coffee maker
collections|Collections|Material|collections
collections_bookmark|Collections Bookmark|Material|collections bookmark
colorize|Colorize|Material|colorize
comment|Comment|Material|comment
comment_bank|Comment Bank|Material|comment bank
comments_disabled|Comments Disabled|Material|comments disabled
commit|Commit|Material|commit
commute|Commute|Material|commute
compare|Compare|Material|compare
compare_arrows|Compare Arrows|Material|compare arrows
compass_calibration|Compass Calibration|Material|compass calibration
compost|Compost|Material|compost
compress|Compress|Material|compress
computer|Computer|Material|computer
"""

private const val RAW_CHUNK_2 =
    """
confirmation_number|Confirmation Number|Material|confirmation number
connect_without_contact|Connect Without Contact|Material|connect without contact
connected_tv|Connected Tv|Material|connected tv
connecting_airports|Connecting Airports|Material|connecting airports
contact_emergency|Contact Emergency|Material|contact emergency
contact_mail|Contact Mail|Material|contact mail
contact_page|Contact Page|Material|contact page
contact_phone|Contact Phone|Material|contact phone
contact_support|Contact Support|Material|contact support
contactless|Contactless|Material|contactless
contacts|Contacts|Material|contacts
content_copy|Content Copy|Material|content copy
content_cut|Content Cut|Material|content cut
content_paste|Content Paste|Material|content paste
content_paste_go|Content Paste Go|Material|content paste go
content_paste_off|Content Paste Off|Material|content paste off
content_paste_search|Content Paste Search|Material|content paste search
contrast|Contrast|Material|contrast
control_camera|Control Camera|Material|control camera
control_point|Control Point|Material|control point
control_point_duplicate|Control Point Duplicate|Material|control point duplicate
cookie|Cookie|Material|cookie
copy_all|Copy All|Material|copy all
copyright|Copyright|Material|copyright
coronavirus|Coronavirus|Material|coronavirus
corporate_fare|Corporate Fare|Material|corporate fare
cottage|Cottage|Material|cottage
countertops|Countertops|Material|countertops
create|Create|Material|create
create_new_folder|Create New Folder|Material|create new folder
credit_card|Credit Card|Material|credit card
credit_card_off|Credit Card Off|Material|credit card off
credit_score|Credit Score|Material|credit score
crib|Crib|Material|crib
crisis_alert|Crisis Alert|Material|crisis alert
crop|Crop|Material|crop
crop_169|Crop 169|Material|crop 169
crop_32|Crop 32|Material|crop 32
crop_54|Crop 54|Material|crop 54
crop_75|Crop 75|Material|crop 75
crop_din|Crop Din|Material|crop din
crop_free|Crop Free|Material|crop free
crop_landscape|Crop Landscape|Material|crop landscape
crop_original|Crop Original|Material|crop original
crop_portrait|Crop Portrait|Material|crop portrait
crop_rotate|Crop Rotate|Material|crop rotate
crop_square|Crop Square|Material|crop square
cruelty_free|Cruelty Free|Material|cruelty free
css|Css|Material|css
currency_bitcoin|Currency Bitcoin|Material|currency bitcoin
currency_exchange|Currency Exchange|Material|currency exchange
currency_franc|Currency Franc|Material|currency franc
currency_lira|Currency Lira|Material|currency lira
currency_pound|Currency Pound|Material|currency pound
currency_ruble|Currency Ruble|Material|currency ruble
currency_rupee|Currency Rupee|Material|currency rupee
currency_yen|Currency Yen|Material|currency yen
currency_yuan|Currency Yuan|Material|currency yuan
curtains|Curtains|Material|curtains
curtains_closed|Curtains Closed|Material|curtains closed
cyclone|Cyclone|Material|cyclone
dangerous|Dangerous|Material|dangerous
dark_mode|Dark Mode|Material|dark mode
dashboard|Dashboard|Material|dashboard
data_array|Data Array|Material|data array
data_exploration|Data Exploration|Material|data exploration
data_saver_off|Data Saver Off|Material|data saver off
data_saver_on|Data Saver On|Material|data saver on
data_thresholding|Data Thresholding|Material|data thresholding
data_usage|Data Usage|Material|data usage
dataset|Dataset|Material|dataset
dataset_linked|Dataset Linked|Material|dataset linked
date_range|Date Range|Material|date range
deblur|Deblur|Material|deblur
deck|Deck|Material|deck
dehaze|Dehaze|Material|dehaze
delete|Delete|Material|delete
delete_forever|Delete Forever|Material|delete forever
delete_outline|Delete Outline|Material|delete outline
delete_sweep|Delete Sweep|Material|delete sweep
delivery_dining|Delivery Dining|Material|delivery dining
density_large|Density Large|Material|density large
density_medium|Density Medium|Material|density medium
density_small|Density Small|Material|density small
departure_board|Departure Board|Material|departure board
deselect|Deselect|Material|deselect
design_services|Design Services|Material|design services
desk|Desk|Material|desk
desktop_access_disabled|Desktop Access Disabled|Material|desktop access disabled
desktop_mac|Desktop Mac|Material|desktop mac
desktop_windows|Desktop Windows|Material|desktop windows
details|Details|Material|details
developer_board|Developer Board|Material|developer board
developer_board_off|Developer Board Off|Material|developer board off
device_hub|Device Hub|Material|device hub
device_thermostat|Device Thermostat|Material|device thermostat
device_unknown|Device Unknown|Material|device unknown
devices|Devices|Material|devices
devices_fold|Devices Fold|Material|devices fold
devices_other|Devices Other|Material|devices other
dialer_sip|Dialer Sip|Material|dialer sip
dialpad|Dialpad|Material|dialpad
difference|Difference|Material|difference
dining|Dining|Material|dining
dinner_dining|Dinner Dining|Material|dinner dining
directions|Directions|Material|directions
directions_boat|Directions Boat|Material|directions boat
directions_boat_filled|Directions Boat Filled|Material|directions boat filled
directions_bus|Directions Bus|Material|directions bus
directions_bus_filled|Directions Bus Filled|Material|directions bus filled
directions_car_filled|Directions Car Filled|Material|directions car filled
directions_off|Directions Off|Material|directions off
directions_railway|Directions Railway|Material|directions railway
directions_railway_filled|Directions Railway Filled|Material|directions railway filled
directions_subway|Directions Subway|Material|directions subway
directions_subway_filled|Directions Subway Filled|Material|directions subway filled
directions_transit|Directions Transit|Material|directions transit
directions_transit_filled|Directions Transit Filled|Material|directions transit filled
directions_walk|Directions Walk|Material|directions walk
dirty_lens|Dirty Lens|Material|dirty lens
disabled_by_default|Disabled By Default|Material|disabled by default
disabled_visible|Disabled Visible|Material|disabled visible
disc_full|Disc Full|Material|disc full
discount|Discount|Material|discount
display_settings|Display Settings|Material|display settings
diversity_1|Diversity 1|Material|diversity 1
diversity_2|Diversity 2|Material|diversity 2
do_disturb|Do Disturb|Material|do disturb
do_disturb_alt|Do Disturb Alt|Material|do disturb alt
do_disturb_off|Do Disturb Off|Material|do disturb off
do_disturb_on|Do Disturb On|Material|do disturb on
do_not_disturb|Do Not Disturb|Material|do not disturb
do_not_disturb_alt|Do Not Disturb Alt|Material|do not disturb alt
do_not_disturb_off|Do Not Disturb Off|Material|do not disturb off
do_not_disturb_on|Do Not Disturb On|Material|do not disturb on
do_not_disturb_on_total_silence|Do Not Disturb On Total Silence|Material|do not disturb on total silence
do_not_step|Do Not Step|Material|do not step
do_not_touch|Do Not Touch|Material|do not touch
dock|Dock|Material|dock
document_scanner|Document Scanner|Material|document scanner
domain|Domain|Material|domain
domain_add|Domain Add|Material|domain add
domain_disabled|Domain Disabled|Material|domain disabled
domain_verification|Domain Verification|Material|domain verification
done|Done|Material|done
done_all|Done All|Material|done all
done_outline|Done Outline|Material|done outline
donut_large|Donut Large|Material|donut large
donut_small|Donut Small|Material|donut small
door_back|Door Back|Material|door back
door_front|Door Front|Material|door front
door_sliding|Door Sliding|Material|door sliding
doorbell|Doorbell|Material|doorbell
double_arrow|Double Arrow|Material|double arrow
downhill_skiing|Downhill Skiing|Material|downhill skiing
download|Download|Material|download
download_done|Download Done|Material|download done
download_for_offline|Download For Offline|Material|download for offline
downloading|Downloading|Material|downloading
drafts|Drafts|Material|drafts
drag_handle|Drag Handle|Material|drag handle
drag_indicator|Drag Indicator|Material|drag indicator
drive_eta|Drive Eta|Material|drive eta
drive_file_move|Drive File Move|Material|drive file move
drive_file_move_rtl|Drive File Move Rtl|Material|drive file move rtl
drive_file_rename_outline|Drive File Rename Outline|Material|drive file rename outline
drive_folder_upload|Drive Folder Upload|Material|drive folder upload
dry|Dry|Material|dry
dry_cleaning|Dry Cleaning|Material|dry cleaning
duo|Duo|Material|duo
dvr|Dvr|Material|dvr
dynamic_feed|Dynamic Feed|Material|dynamic feed
dynamic_form|Dynamic Form|Material|dynamic form
e_mobiledata|E Mobiledata|Material|e mobiledata
earbuds|Earbuds|Material|earbuds
earbuds_battery|Earbuds Battery|Material|earbuds battery
east|East|Material|east
edgesensor_high|Edgesensor High|Material|edgesensor high
edgesensor_low|Edgesensor Low|Material|edgesensor low
edit|Edit|Material|edit
edit_attributes|Edit Attributes|Material|edit attributes
edit_calendar|Edit Calendar|Material|edit calendar
edit_location|Edit Location|Material|edit location
edit_location_alt|Edit Location Alt|Material|edit location alt
edit_notifications|Edit Notifications|Material|edit notifications
edit_off|Edit Off|Material|edit off
edit_road|Edit Road|Material|edit road
egg|Egg|Material|egg
egg_alt|Egg Alt|Material|egg alt
eject|Eject|Material|eject
elderly|Elderly|Material|elderly
elderly_woman|Elderly Woman|Material|elderly woman
electric_bike|Electric Bike|Material|electric bike
electric_bolt|Electric Bolt|Material|electric bolt
electric_car|Electric Car|Material|electric car
electric_meter|Electric Meter|Material|electric meter
electric_moped|Electric Moped|Material|electric moped
electric_rickshaw|Electric Rickshaw|Material|electric rickshaw
electric_scooter|Electric Scooter|Material|electric scooter
electrical_services|Electrical Services|Material|electrical services
elevator|Elevator|Material|elevator
email|Email|Material|email
emergency|Emergency|Material|emergency
emergency_recording|Emergency Recording|Material|emergency recording
emergency_share|Emergency Share|Material|emergency share
emoji_emotions|Emoji Emotions|Material|emoji emotions
emoji_flags|Emoji Flags|Material|emoji flags
emoji_food_beverage|Emoji Food Beverage|Material|emoji food beverage
emoji_nature|Emoji Nature|Material|emoji nature
emoji_objects|Emoji Objects|Material|emoji objects
emoji_people|Emoji People|Material|emoji people
emoji_symbols|Emoji Symbols|Material|emoji symbols
emoji_transportation|Emoji Transportation|Material|emoji transportation
energy_savings_leaf|Energy Savings Leaf|Material|energy savings leaf
enhanced_encryption|Enhanced Encryption|Material|enhanced encryption
equalizer|Equalizer|Material|equalizer
error|Error|Material|error
error_outline|Error Outline|Material|error outline
escalator|Escalator|Material|escalator
escalator_warning|Escalator Warning|Material|escalator warning
euro|Euro|Material|euro
euro_symbol|Euro Symbol|Material|euro symbol
ev_station|Ev Station|Material|ev station
event|Event|Material|event
event_available|Event Available|Material|event available
event_busy|Event Busy|Material|event busy
event_repeat|Event Repeat|Material|event repeat
event_seat|Event Seat|Material|event seat
exit_to_app|Exit To App|Material|exit to app
expand|Expand|Material|expand
expand_circle_down|Expand Circle Down|Material|expand circle down
expand_less|Expand Less|Material|expand less
expand_more|Expand More|Material|expand more
explicit|Explicit|Material|explicit
explore_off|Explore Off|Material|explore off
exposure|Exposure|Material|exposure
exposure_neg_1|Exposure Neg 1|Material|exposure neg 1
exposure_neg_2|Exposure Neg 2|Material|exposure neg 2
exposure_plus_1|Exposure Plus 1|Material|exposure plus 1
exposure_plus_2|Exposure Plus 2|Material|exposure plus 2
exposure_zero|Exposure Zero|Material|exposure zero
extension_off|Extension Off|Material|extension off
face|Face|Material|face
face_2|Face 2|Material|face 2
face_3|Face 3|Material|face 3
face_4|Face 4|Material|face 4
face_5|Face 5|Material|face 5
face_6|Face 6|Material|face 6
face_retouching_natural|Face Retouching Natural|Material|face retouching natural
face_retouching_off|Face Retouching Off|Material|face retouching off
facebook|Facebook|Material|facebook
factory|Factory|Material|factory
family_restroom|Family Restroom|Material|family restroom
fast_forward|Fast Forward|Material|fast forward
fast_rewind|Fast Rewind|Material|fast rewind
fastfood|Fastfood|Material|fastfood
favorite_border|Favorite Border|Material|favorite border
fax|Fax|Material|fax
featured_play_list|Featured Play List|Material|featured play list
featured_video|Featured Video|Material|featured video
feed|Feed|Material|feed
feedback|Feedback|Material|feedback
female|Female|Material|female
fence|Fence|Material|fence
festival|Festival|Material|festival
fiber_dvr|Fiber Dvr|Material|fiber dvr
fiber_manual_record|Fiber Manual Record|Material|fiber manual record
fiber_new|Fiber New|Material|fiber new
fiber_pin|Fiber Pin|Material|fiber pin
fiber_smart_record|Fiber Smart Record|Material|fiber smart record
file_copy|File Copy|Material|file copy
file_download|File Download|Material|file download
file_download_done|File Download Done|Material|file download done
file_download_off|File Download Off|Material|file download off
file_open|File Open|Material|file open
file_present|File Present|Material|file present
file_upload|File Upload|Material|file upload
filter|Filter|Material|filter
filter_1|Filter 1|Material|filter 1
filter_2|Filter 2|Material|filter 2
filter_3|Filter 3|Material|filter 3
filter_4|Filter 4|Material|filter 4
filter_5|Filter 5|Material|filter 5
filter_6|Filter 6|Material|filter 6
filter_7|Filter 7|Material|filter 7
filter_8|Filter 8|Material|filter 8
filter_9|Filter 9|Material|filter 9
filter_9_plus|Filter 9 Plus|Material|filter 9 plus
filter_alt|Filter Alt|Material|filter alt
filter_alt_off|Filter Alt Off|Material|filter alt off
filter_b_and_w|Filter B And W|Material|filter b and w
filter_center_focus|Filter Center Focus|Material|filter center focus
filter_drama|Filter Drama|Material|filter drama
filter_frames|Filter Frames|Material|filter frames
filter_hdr|Filter Hdr|Material|filter hdr
filter_list|Filter List|Material|filter list
filter_list_off|Filter List Off|Material|filter list off
filter_none|Filter None|Material|filter none
filter_tilt_shift|Filter Tilt Shift|Material|filter tilt shift
filter_vintage|Filter Vintage|Material|filter vintage
find_in_page|Find In Page|Material|find in page
find_replace|Find Replace|Material|find replace
fingerprint|Fingerprint|Material|fingerprint
fire_extinguisher|Fire Extinguisher|Material|fire extinguisher
fire_hydrant_alt|Fire Hydrant Alt|Material|fire hydrant alt
fire_truck|Fire Truck|Material|fire truck
fireplace|Fireplace|Material|fireplace
first_page|First Page|Material|first page
fit_screen|Fit Screen|Material|fit screen
fitbit|Fitbit|Material|fitbit
flag_circle|Flag Circle|Material|flag circle
flaky|Flaky|Material|flaky
flare|Flare|Material|flare
flash_auto|Flash Auto|Material|flash auto
flash_off|Flash Off|Material|flash off
flash_on|Flash On|Material|flash on
flashlight_off|Flashlight Off|Material|flashlight off
flashlight_on|Flashlight On|Material|flashlight on
flatware|Flatware|Material|flatware
flight_class|Flight Class|Material|flight class
flight_land|Flight Land|Material|flight land
flight_takeoff|Flight Takeoff|Material|flight takeoff
flip|Flip|Material|flip
flip_camera_android|Flip Camera Android|Material|flip camera android
flip_camera_ios|Flip Camera Ios|Material|flip camera ios
flip_to_back|Flip To Back|Material|flip to back
flip_to_front|Flip To Front|Material|flip to front
flood|Flood|Material|flood
flourescent|Flourescent|Material|flourescent
fluorescent|Fluorescent|Material|fluorescent
flutter_dash|Flutter Dash|Material|flutter dash
fmd_bad|Fmd Bad|Material|fmd bad
fmd_good|Fmd Good|Material|fmd good
folder_copy|Folder Copy|Material|folder copy
folder_delete|Folder Delete|Material|folder delete
folder_off|Folder Off|Material|folder off
folder_shared|Folder Shared|Material|folder shared
folder_special|Folder Special|Material|folder special
folder_zip|Folder Zip|Material|folder zip
follow_the_signs|Follow The Signs|Material|follow the signs
font_download|Font Download|Material|font download
font_download_off|Font Download Off|Material|font download off
food_bank|Food Bank|Material|food bank
forest|Forest|Material|forest
fork_left|Fork Left|Material|fork left
fork_right|Fork Right|Material|fork right
format_align_center|Format Align Center|Material|format align center
format_align_justify|Format Align Justify|Material|format align justify
format_align_left|Format Align Left|Material|format align left
format_align_right|Format Align Right|Material|format align right
format_bold|Format Bold|Material|format bold
format_clear|Format Clear|Material|format clear
format_color_fill|Format Color Fill|Material|format color fill
format_color_reset|Format Color Reset|Material|format color reset
format_color_text|Format Color Text|Material|format color text
format_indent_decrease|Format Indent Decrease|Material|format indent decrease
format_indent_increase|Format Indent Increase|Material|format indent increase
format_italic|Format Italic|Material|format italic
format_line_spacing|Format Line Spacing|Material|format line spacing
format_list_bulleted|Format List Bulleted|Material|format list bulleted
format_list_numbered|Format List Numbered|Material|format list numbered
format_list_numbered_rtl|Format List Numbered Rtl|Material|format list numbered rtl
format_overline|Format Overline|Material|format overline
format_paint|Format Paint|Material|format paint
format_quote|Format Quote|Material|format quote
format_shapes|Format Shapes|Material|format shapes
format_size|Format Size|Material|format size
format_strikethrough|Format Strikethrough|Material|format strikethrough
format_textdirection_l_to_r|Format Textdirection L To R|Material|format textdirection l to r
format_textdirection_r_to_l|Format Textdirection R To L|Material|format textdirection r to l
format_underlined|Format Underlined|Material|format underlined
fort|Fort|Material|fort
forward|Forward|Material|forward
forward_10|Forward 10|Material|forward 10
forward_30|Forward 30|Material|forward 30
forward_5|Forward 5|Material|forward 5
forward_to_inbox|Forward To Inbox|Material|forward to inbox
foundation|Foundation|Material|foundation
free_breakfast|Free Breakfast|Material|free breakfast
free_cancellation|Free Cancellation|Material|free cancellation
front_hand|Front Hand|Material|front hand
fullscreen|Fullscreen|Material|fullscreen
fullscreen_exit|Fullscreen Exit|Material|fullscreen exit
functions|Functions|Material|functions
g_mobiledata|G Mobiledata|Material|g mobiledata
g_translate|G Translate|Material|g translate
gamepad|Gamepad|Material|gamepad
games|Games|Material|games
garage|Garage|Material|garage
gas_meter|Gas Meter|Material|gas meter
gavel|Gavel|Material|gavel
generating_tokens|Generating Tokens|Material|generating tokens
gesture|Gesture|Material|gesture
get_app|Get App|Material|get app
gif|Gif|Material|gif
gif_box|Gif Box|Material|gif box
girl|Girl|Material|girl
gite|Gite|Material|gite
golf_course|Golf Course|Material|golf course
gpp_bad|Gpp Bad|Material|gpp bad
gpp_good|Gpp Good|Material|gpp good
gpp_maybe|Gpp Maybe|Material|gpp maybe
gps_fixed|Gps Fixed|Material|gps fixed
gps_not_fixed|Gps Not Fixed|Material|gps not fixed
gps_off|Gps Off|Material|gps off
grade|Grade|Material|grade
gradient|Gradient|Material|gradient
grading|Grading|Material|grading
grain|Grain|Material|grain
grass|Grass|Material|grass
grid_3x_3|Grid 3x 3|Material|grid 3x 3
grid_4x_4|Grid 4x 4|Material|grid 4x 4
grid_goldenratio|Grid Goldenratio|Material|grid goldenratio
grid_off|Grid Off|Material|grid off
grid_on|Grid On|Material|grid on
grid_view|Grid View|Material|grid view
group_add|Group Add|Material|group add
group_off|Group Off|Material|group off
group_remove|Group Remove|Material|group remove
group_work|Group Work|Material|group work
groups|Groups|Material|groups
groups_2|Groups 2|Material|groups 2
groups_3|Groups 3|Material|groups 3
h_mobiledata|H Mobiledata|Material|h mobiledata
h_plus_mobiledata|H Plus Mobiledata|Material|h plus mobiledata
hail|Hail|Material|hail
hd|Hd|Material|hd
hdr_auto|Hdr Auto|Material|hdr auto
hdr_auto_select|Hdr Auto Select|Material|hdr auto select
hdr_enhanced_select|Hdr Enhanced Select|Material|hdr enhanced select
hdr_off|Hdr Off|Material|hdr off
hdr_off_select|Hdr Off Select|Material|hdr off select
hdr_on|Hdr On|Material|hdr on
hdr_on_select|Hdr On Select|Material|hdr on select
hdr_plus|Hdr Plus|Material|hdr plus
hdr_strong|Hdr Strong|Material|hdr strong
hdr_weak|Hdr Weak|Material|hdr weak
headphones_battery|Headphones Battery|Material|headphones battery
headset|Headset|Material|headset
headset_mic|Headset Mic|Material|headset mic
headset_off|Headset Off|Material|headset off
healing|Healing|Material|healing
health_and_safety|Health And Safety|Material|health and safety
hearing|Hearing|Material|hearing
hearing_disabled|Hearing Disabled|Material|hearing disabled
heart_broken|Heart Broken|Material|heart broken
heat_pump|Heat Pump|Material|heat pump
height|Height|Material|height
help|Help|Material|help
help_center|Help Center|Material|help center
help_outline|Help Outline|Material|help outline
hevc|Hevc|Material|hevc
hexagon|Hexagon|Material|hexagon
hide_image|Hide Image|Material|hide image
hide_source|Hide Source|Material|hide source
high_quality|High Quality|Material|high quality
highlight|Highlight|Material|highlight
highlight_alt|Highlight Alt|Material|highlight alt
highlight_off|Highlight Off|Material|highlight off
history|History|Material|history
history_edu|History Edu|Material|history edu
history_toggle_off|History Toggle Off|Material|history toggle off
hive|Hive|Material|hive
hls|Hls|Material|hls
hls_off|Hls Off|Material|hls off
holiday_village|Holiday Village|Material|holiday village
home_max|Home Max|Material|home max
home_mini|Home Mini|Material|home mini
home_repair_service|Home Repair Service|Material|home repair service
home_work|Home Work|Material|home work
horizontal_distribute|Horizontal Distribute|Material|horizontal distribute
horizontal_rule|Horizontal Rule|Material|horizontal rule
horizontal_split|Horizontal Split|Material|horizontal split
hot_tub|Hot Tub|Material|hot tub
hotel|Hotel|Material|hotel
hotel_class|Hotel Class|Material|hotel class
hourglass_disabled|Hourglass Disabled|Material|hourglass disabled
hourglass_empty|Hourglass Empty|Material|hourglass empty
hourglass_full|Hourglass Full|Material|hourglass full
hourglass_top|Hourglass Top|Material|hourglass top
house|House|Material|house
house_siding|House Siding|Material|house siding
houseboat|Houseboat|Material|houseboat
how_to_reg|How To Reg|Material|how to reg
how_to_vote|How To Vote|Material|how to vote
html|Html|Material|html
http|Http|Material|http
https|Https|Material|https
hub|Hub|Material|hub
hvac|Hvac|Material|hvac
ice_skating|Ice Skating|Material|ice skating
icecream|Icecream|Material|icecream
image|Image|Material|image
image_aspect_ratio|Image Aspect Ratio|Material|image aspect ratio
image_not_supported|Image Not Supported|Material|image not supported
image_search|Image Search|Material|image search
imagesearch_roller|Imagesearch Roller|Material|imagesearch roller
import_contacts|Import Contacts|Material|import contacts
import_export|Import Export|Material|import export
important_devices|Important Devices|Material|important devices
inbox|Inbox|Material|inbox
incomplete_circle|Incomplete Circle|Material|incomplete circle
indeterminate_check_box|Indeterminate Check Box|Material|indeterminate check box
info|Info|Material|info
input|Input|Material|input
insert_chart|Insert Chart|Material|insert chart
insert_chart_outlined|Insert Chart Outlined|Material|insert chart outlined
insert_comment|Insert Comment|Material|insert comment
insert_drive_file|Insert Drive File|Material|insert drive file
insert_emoticon|Insert Emoticon|Material|insert emoticon
insert_invitation|Insert Invitation|Material|insert invitation
insert_link|Insert Link|Material|insert link
insert_page_break|Insert Page Break|Material|insert page break
insert_photo|Insert Photo|Material|insert photo
install_desktop|Install Desktop|Material|install desktop
install_mobile|Install Mobile|Material|install mobile
interests|Interests|Material|interests
interpreter_mode|Interpreter Mode|Material|interpreter mode
inventory|Inventory|Material|inventory
invert_colors|Invert Colors|Material|invert colors
invert_colors_off|Invert Colors Off|Material|invert colors off
ios_share|Ios Share|Material|ios share
iron|Iron|Material|iron
iso|Iso|Material|iso
javascript|Javascript|Material|javascript
join_full|Join Full|Material|join full
join_inner|Join Inner|Material|join inner
join_left|Join Left|Material|join left
join_right|Join Right|Material|join right
kayaking|Kayaking|Material|kayaking
kebab_dining|Kebab Dining|Material|kebab dining
key_off|Key Off|Material|key off
keyboard|Keyboard|Material|keyboard
keyboard_alt|Keyboard Alt|Material|keyboard alt
keyboard_arrow_down|Keyboard Arrow Down|Material|keyboard arrow down
keyboard_arrow_left|Keyboard Arrow Left|Material|keyboard arrow left
keyboard_arrow_right|Keyboard Arrow Right|Material|keyboard arrow right
keyboard_arrow_up|Keyboard Arrow Up|Material|keyboard arrow up
keyboard_backspace|Keyboard Backspace|Material|keyboard backspace
keyboard_capslock|Keyboard Capslock|Material|keyboard capslock
keyboard_command_key|Keyboard Command Key|Material|keyboard command key
keyboard_control_key|Keyboard Control Key|Material|keyboard control key
keyboard_double_arrow_down|Keyboard Double Arrow Down|Material|keyboard double arrow down
keyboard_double_arrow_left|Keyboard Double Arrow Left|Material|keyboard double arrow left
keyboard_double_arrow_right|Keyboard Double Arrow Right|Material|keyboard double arrow right
keyboard_double_arrow_up|Keyboard Double Arrow Up|Material|keyboard double arrow up
keyboard_hide|Keyboard Hide|Material|keyboard hide
keyboard_option_key|Keyboard Option Key|Material|keyboard option key
keyboard_return|Keyboard Return|Material|keyboard return
keyboard_tab|Keyboard Tab|Material|keyboard tab
"""

private const val RAW_CHUNK_3 =
    """
keyboard_voice|Keyboard Voice|Material|keyboard voice
king_bed|King Bed|Material|king bed
kitesurfing|Kitesurfing|Material|kitesurfing
label_important|Label Important|Material|label important
label_off|Label Off|Material|label off
lan|Lan|Material|lan
landscape|Landscape|Material|landscape
landslide|Landslide|Material|landslide
language|Language|Material|language
laptop|Laptop|Material|laptop
laptop_chromebook|Laptop Chromebook|Material|laptop chromebook
laptop_mac|Laptop Mac|Material|laptop mac
laptop_windows|Laptop Windows|Material|laptop windows
last_page|Last Page|Material|last page
launch|Launch|Material|launch
layers|Layers|Material|layers
layers_clear|Layers Clear|Material|layers clear
leak_add|Leak Add|Material|leak add
leak_remove|Leak Remove|Material|leak remove
leave_bags_at_home|Leave Bags At Home|Material|leave bags at home
legend_toggle|Legend Toggle|Material|legend toggle
lens|Lens|Material|lens
lens_blur|Lens Blur|Material|lens blur
library_add|Library Add|Material|library add
library_add_check|Library Add Check|Material|library add check
library_music|Library Music|Material|library music
light|Light|Material|light
light_mode|Light Mode|Material|light mode
lightbulb_circle|Lightbulb Circle|Material|lightbulb circle
line_axis|Line Axis|Material|line axis
line_style|Line Style|Material|line style
line_weight|Line Weight|Material|line weight
linear_scale|Linear Scale|Material|linear scale
link|Link|Material|link
link_off|Link Off|Material|link off
linked_camera|Linked Camera|Material|linked camera
liquor|Liquor|Material|liquor
list|List|Material|list
list_alt|List Alt|Material|list alt
live_help|Live Help|Material|live help
live_tv|Live Tv|Material|live tv
living|Living|Material|living
local_activity|Local Activity|Material|local activity
local_airport|Local Airport|Material|local airport
local_atm|Local Atm|Material|local atm
local_bar|Local Bar|Material|local bar
local_car_wash|Local Car Wash|Material|local car wash
local_convenience_store|Local Convenience Store|Material|local convenience store
local_dining|Local Dining|Material|local dining
local_drink|Local Drink|Material|local drink
local_florist|Local Florist|Material|local florist
local_gas_station|Local Gas Station|Material|local gas station
local_grocery_store|Local Grocery Store|Material|local grocery store
local_hospital|Local Hospital|Material|local hospital
local_hotel|Local Hotel|Material|local hotel
local_laundry_service|Local Laundry Service|Material|local laundry service
local_library|Local Library|Material|local library
local_mall|Local Mall|Material|local mall
local_movies|Local Movies|Material|local movies
local_offer|Local Offer|Material|local offer
local_parking|Local Parking|Material|local parking
local_pharmacy|Local Pharmacy|Material|local pharmacy
local_phone|Local Phone|Material|local phone
local_pizza|Local Pizza|Material|local pizza
local_play|Local Play|Material|local play
local_police|Local Police|Material|local police
local_post_office|Local Post Office|Material|local post office
local_printshop|Local Printshop|Material|local printshop
local_see|Local See|Material|local see
local_shipping|Local Shipping|Material|local shipping
local_taxi|Local Taxi|Material|local taxi
location_city|Location City|Material|location city
location_disabled|Location Disabled|Material|location disabled
location_off|Location Off|Material|location off
location_on|Location On|Material|location on
location_searching|Location Searching|Material|location searching
lock_clock|Lock Clock|Material|lock clock
lock_open|Lock Open|Material|lock open
lock_person|Lock Person|Material|lock person
lock_reset|Lock Reset|Material|lock reset
login|Login|Material|login
logo_dev|Logo Dev|Material|logo dev
logout|Logout|Material|logout
looks|Looks|Material|looks
looks_3|Looks 3|Material|looks 3
looks_4|Looks 4|Material|looks 4
looks_5|Looks 5|Material|looks 5
looks_6|Looks 6|Material|looks 6
looks_one|Looks One|Material|looks one
looks_two|Looks Two|Material|looks two
loop|Loop|Material|loop
loupe|Loupe|Material|loupe
low_priority|Low Priority|Material|low priority
loyalty|Loyalty|Material|loyalty
lte_mobiledata|Lte Mobiledata|Material|lte mobiledata
lte_plus_mobiledata|Lte Plus Mobiledata|Material|lte plus mobiledata
lunch_dining|Lunch Dining|Material|lunch dining
lyrics|Lyrics|Material|lyrics
macro_off|Macro Off|Material|macro off
mail_lock|Mail Lock|Material|mail lock
mail_outline|Mail Outline|Material|mail outline
male|Male|Material|male
man|Man|Material|man
man_2|Man 2|Material|man 2
man_3|Man 3|Material|man 3
man_4|Man 4|Material|man 4
manage_accounts|Manage Accounts|Material|manage accounts
manage_history|Manage History|Material|manage history
manage_search|Manage Search|Material|manage search
maps_home_work|Maps Home Work|Material|maps home work
maps_ugc|Maps Ugc|Material|maps ugc
margin|Margin|Material|margin
mark_as_unread|Mark As Unread|Material|mark as unread
mark_chat_read|Mark Chat Read|Material|mark chat read
mark_chat_unread|Mark Chat Unread|Material|mark chat unread
mark_email_read|Mark Email Read|Material|mark email read
mark_email_unread|Mark Email Unread|Material|mark email unread
mark_unread_chat_alt|Mark Unread Chat Alt|Material|mark unread chat alt
markunread|Markunread|Material|markunread
markunread_mailbox|Markunread Mailbox|Material|markunread mailbox
masks|Masks|Material|masks
maximize|Maximize|Material|maximize
media_bluetooth_off|Media Bluetooth Off|Material|media bluetooth off
media_bluetooth_on|Media Bluetooth On|Material|media bluetooth on
mediation|Mediation|Material|mediation
medical_information|Medical Information|Material|medical information
medical_services|Medical Services|Material|medical services
medication|Medication|Material|medication
meeting_room|Meeting Room|Material|meeting room
menu|Menu|Material|menu
menu_open|Menu Open|Material|menu open
merge|Merge|Material|merge
merge_type|Merge Type|Material|merge type
message|Message|Material|message
mic_external_off|Mic External Off|Material|mic external off
mic_external_on|Mic External On|Material|mic external on
mic_none|Mic None|Material|mic none
mic_off|Mic Off|Material|mic off
microwave|Microwave|Material|microwave
minimize|Minimize|Material|minimize
minor_crash|Minor Crash|Material|minor crash
miscellaneous_services|Miscellaneous Services|Material|miscellaneous services
missed_video_call|Missed Video Call|Material|missed video call
mms|Mms|Material|mms
mobile_friendly|Mobile Friendly|Material|mobile friendly
mobile_off|Mobile Off|Material|mobile off
mobile_screen_share|Mobile Screen Share|Material|mobile screen share
mobiledata_off|Mobiledata Off|Material|mobiledata off
mode|Mode|Material|mode
mode_comment|Mode Comment|Material|mode comment
mode_edit|Mode Edit|Material|mode edit
mode_edit_outline|Mode Edit Outline|Material|mode edit outline
mode_fan_off|Mode Fan Off|Material|mode fan off
mode_night|Mode Night|Material|mode night
mode_of_travel|Mode Of Travel|Material|mode of travel
mode_standby|Mode Standby|Material|mode standby
model_training|Model Training|Material|model training
monetization_on|Monetization On|Material|monetization on
money|Money|Material|money
money_off|Money Off|Material|money off
money_off_csred|Money Off Csred|Material|money off csred
monitor|Monitor|Material|monitor
monitor_weight|Monitor Weight|Material|monitor weight
monochrome_photos|Monochrome Photos|Material|monochrome photos
mood|Mood|Material|mood
mood_bad|Mood Bad|Material|mood bad
moped|Moped|Material|moped
more|More|Material|more
more_horiz|More Horiz|Material|more horiz
more_time|More Time|Material|more time
more_vert|More Vert|Material|more vert
mosque|Mosque|Material|mosque
motion_photos_auto|Motion Photos Auto|Material|motion photos auto
motion_photos_off|Motion Photos Off|Material|motion photos off
motion_photos_on|Motion Photos On|Material|motion photos on
motion_photos_pause|Motion Photos Pause|Material|motion photos pause
motion_photos_paused|Motion Photos Paused|Material|motion photos paused
motorcycle|Motorcycle|Material|motorcycle
mouse|Mouse|Material|mouse
move_down|Move Down|Material|move down
move_to_inbox|Move To Inbox|Material|move to inbox
move_up|Move Up|Material|move up
movie_creation|Movie Creation|Material|movie creation
movie_filter|Movie Filter|Material|movie filter
moving|Moving|Material|moving
mp|Mp|Material|mp
multiline_chart|Multiline Chart|Material|multiline chart
multiple_stop|Multiple Stop|Material|multiple stop
museum|Museum|Material|museum
music_off|Music Off|Material|music off
music_video|Music Video|Material|music video
my_location|My Location|Material|my location
nat|Nat|Material|nat
nature|Nature|Material|nature
nature_people|Nature People|Material|nature people
navigate_before|Navigate Before|Material|navigate before
navigate_next|Navigate Next|Material|navigate next
navigation|Navigation|Material|navigation
near_me|Near Me|Material|near me
near_me_disabled|Near Me Disabled|Material|near me disabled
nearby_error|Nearby Error|Material|nearby error
nearby_off|Nearby Off|Material|nearby off
nest_cam_wired_stand|Nest Cam Wired Stand|Material|nest cam wired stand
network_cell|Network Cell|Material|network cell
network_check|Network Check|Material|network check
network_locked|Network Locked|Material|network locked
network_ping|Network Ping|Material|network ping
network_wifi|Network Wifi|Material|network wifi
network_wifi_1_bar|Network Wifi 1 Bar|Material|network wifi 1 bar
network_wifi_2_bar|Network Wifi 2 Bar|Material|network wifi 2 bar
network_wifi_3_bar|Network Wifi 3 Bar|Material|network wifi 3 bar
new_label|New Label|Material|new label
new_releases|New Releases|Material|new releases
newspaper|Newspaper|Material|newspaper
next_plan|Next Plan|Material|next plan
next_week|Next Week|Material|next week
nfc|Nfc|Material|nfc
night_shelter|Night Shelter|Material|night shelter
nightlife|Nightlife|Material|nightlife
nightlight|Nightlight|Material|nightlight
nightlight_round|Nightlight Round|Material|nightlight round
no_accounts|No Accounts|Material|no accounts
no_adult_content|No Adult Content|Material|no adult content
no_backpack|No Backpack|Material|no backpack
no_cell|No Cell|Material|no cell
no_crash|No Crash|Material|no crash
no_drinks|No Drinks|Material|no drinks
no_encryption|No Encryption|Material|no encryption
no_encryption_gmailerrorred|No Encryption Gmailerrorred|Material|no encryption gmailerrorred
no_flash|No Flash|Material|no flash
no_food|No Food|Material|no food
no_luggage|No Luggage|Material|no luggage
no_meals|No Meals|Material|no meals
no_meeting_room|No Meeting Room|Material|no meeting room
no_photography|No Photography|Material|no photography
no_sim|No Sim|Material|no sim
no_stroller|No Stroller|Material|no stroller
no_transfer|No Transfer|Material|no transfer
noise_aware|Noise Aware|Material|noise aware
noise_control_off|Noise Control Off|Material|noise control off
nordic_walking|Nordic Walking|Material|nordic walking
north|North|Material|north
north_east|North East|Material|north east
north_west|North West|Material|north west
not_accessible|Not Accessible|Material|not accessible
not_interested|Not Interested|Material|not interested
not_listed_location|Not Listed Location|Material|not listed location
not_started|Not Started|Material|not started
note|Note|Material|note
note_add|Note Add|Material|note add
note_alt|Note Alt|Material|note alt
notes|Notes|Material|notes
notification_add|Notification Add|Material|notification add
notification_important|Notification Important|Material|notification important
notifications|Notifications|Material|notifications
notifications_active|Notifications Active|Material|notifications active
notifications_none|Notifications None|Material|notifications none
notifications_off|Notifications Off|Material|notifications off
notifications_paused|Notifications Paused|Material|notifications paused
numbers|Numbers|Material|numbers
offline_bolt|Offline Bolt|Material|offline bolt
offline_pin|Offline Pin|Material|offline pin
offline_share|Offline Share|Material|offline share
oil_barrel|Oil Barrel|Material|oil barrel
on_device_training|On Device Training|Material|on device training
ondemand_video|Ondemand Video|Material|ondemand video
online_prediction|Online Prediction|Material|online prediction
opacity|Opacity|Material|opacity
open_in_browser|Open In Browser|Material|open in browser
open_in_full|Open In Full|Material|open in full
open_in_new|Open In New|Material|open in new
open_in_new_off|Open In New Off|Material|open in new off
open_with|Open With|Material|open with
other_houses|Other Houses|Material|other houses
outbond|Outbond|Material|outbond
outbound|Outbound|Material|outbound
outbox|Outbox|Material|outbox
outdoor_grill|Outdoor Grill|Material|outdoor grill
outlet|Outlet|Material|outlet
outlined_flag|Outlined Flag|Material|outlined flag
output|Output|Material|output
padding|Padding|Material|padding
pages|Pages|Material|pages
pageview|Pageview|Material|pageview
paid|Paid|Material|paid
pan_tool|Pan Tool|Material|pan tool
pan_tool_alt|Pan Tool Alt|Material|pan tool alt
panorama|Panorama|Material|panorama
panorama_fish_eye|Panorama Fish Eye|Material|panorama fish eye
panorama_horizontal|Panorama Horizontal|Material|panorama horizontal
panorama_horizontal_select|Panorama Horizontal Select|Material|panorama horizontal select
panorama_photosphere|Panorama Photosphere|Material|panorama photosphere
panorama_photosphere_select|Panorama Photosphere Select|Material|panorama photosphere select
panorama_vertical|Panorama Vertical|Material|panorama vertical
panorama_vertical_select|Panorama Vertical Select|Material|panorama vertical select
panorama_wide_angle|Panorama Wide Angle|Material|panorama wide angle
panorama_wide_angle_select|Panorama Wide Angle Select|Material|panorama wide angle select
paragliding|Paragliding|Material|paragliding
party_mode|Party Mode|Material|party mode
password|Password|Material|password
pattern|Pattern|Material|pattern
pause|Pause|Material|pause
pause_circle|Pause Circle|Material|pause circle
pause_circle_filled|Pause Circle Filled|Material|pause circle filled
pause_circle_outline|Pause Circle Outline|Material|pause circle outline
pause_presentation|Pause Presentation|Material|pause presentation
payment|Payment|Material|payment
pedal_bike|Pedal Bike|Material|pedal bike
pending|Pending|Material|pending
pending_actions|Pending Actions|Material|pending actions
pentagon|Pentagon|Material|pentagon
people|People|Material|people
people_alt|People Alt|Material|people alt
people_outline|People Outline|Material|people outline
percent|Percent|Material|percent
perm_camera_mic|Perm Camera Mic|Material|perm camera mic
perm_contact_calendar|Perm Contact Calendar|Material|perm contact calendar
perm_data_setting|Perm Data Setting|Material|perm data setting
perm_device_information|Perm Device Information|Material|perm device information
perm_identity|Perm Identity|Material|perm identity
perm_media|Perm Media|Material|perm media
perm_phone_msg|Perm Phone Msg|Material|perm phone msg
perm_scan_wifi|Perm Scan Wifi|Material|perm scan wifi
person_2|Person 2|Material|person 2
person_3|Person 3|Material|person 3
person_4|Person 4|Material|person 4
person_add|Person Add|Material|person add
person_add_alt|Person Add Alt|Material|person add alt
person_add_alt_1|Person Add Alt 1|Material|person add alt 1
person_add_disabled|Person Add Disabled|Material|person add disabled
person_off|Person Off|Material|person off
person_outline|Person Outline|Material|person outline
person_pin|Person Pin|Material|person pin
person_pin_circle|Person Pin Circle|Material|person pin circle
person_remove|Person Remove|Material|person remove
person_remove_alt_1|Person Remove Alt 1|Material|person remove alt 1
person_search|Person Search|Material|person search
personal_injury|Personal Injury|Material|personal injury
personal_video|Personal Video|Material|personal video
pest_control|Pest Control|Material|pest control
pest_control_rodent|Pest Control Rodent|Material|pest control rodent
phishing|Phishing|Material|phishing
phone|Phone|Material|phone
phone_android|Phone Android|Material|phone android
phone_bluetooth_speaker|Phone Bluetooth Speaker|Material|phone bluetooth speaker
phone_callback|Phone Callback|Material|phone callback
phone_disabled|Phone Disabled|Material|phone disabled
phone_enabled|Phone Enabled|Material|phone enabled
phone_forwarded|Phone Forwarded|Material|phone forwarded
phone_in_talk|Phone In Talk|Material|phone in talk
phone_iphone|Phone Iphone|Material|phone iphone
phone_locked|Phone Locked|Material|phone locked
phone_missed|Phone Missed|Material|phone missed
phone_paused|Phone Paused|Material|phone paused
phonelink|Phonelink|Material|phonelink
phonelink_erase|Phonelink Erase|Material|phonelink erase
phonelink_lock|Phonelink Lock|Material|phonelink lock
phonelink_off|Phonelink Off|Material|phonelink off
phonelink_ring|Phonelink Ring|Material|phonelink ring
phonelink_setup|Phonelink Setup|Material|phonelink setup
photo|Photo|Material|photo
photo_album|Photo Album|Material|photo album
photo_camera_back|Photo Camera Back|Material|photo camera back
photo_camera_front|Photo Camera Front|Material|photo camera front
photo_filter|Photo Filter|Material|photo filter
photo_library|Photo Library|Material|photo library
photo_size_select_actual|Photo Size Select Actual|Material|photo size select actual
photo_size_select_large|Photo Size Select Large|Material|photo size select large
photo_size_select_small|Photo Size Select Small|Material|photo size select small
php|Php|Material|php
piano_off|Piano Off|Material|piano off
picture_as_pdf|Picture As Pdf|Material|picture as pdf
picture_in_picture|Picture In Picture|Material|picture in picture
picture_in_picture_alt|Picture In Picture Alt|Material|picture in picture alt
pie_chart|Pie Chart|Material|pie chart
pie_chart_outline|Pie Chart Outline|Material|pie chart outline
pin|Pin|Material|pin
pin_drop|Pin Drop|Material|pin drop
pin_end|Pin End|Material|pin end
pin_invoke|Pin Invoke|Material|pin invoke
pinch|Pinch|Material|pinch
pivot_table_chart|Pivot Table Chart|Material|pivot table chart
pix|Pix|Material|pix
plagiarism|Plagiarism|Material|plagiarism
play_arrow|Play Arrow|Material|play arrow
play_circle|Play Circle|Material|play circle
play_circle_filled|Play Circle Filled|Material|play circle filled
play_circle_outline|Play Circle Outline|Material|play circle outline
play_disabled|Play Disabled|Material|play disabled
play_for_work|Play For Work|Material|play for work
play_lesson|Play Lesson|Material|play lesson
playlist_add|Playlist Add|Material|playlist add
playlist_add_check|Playlist Add Check|Material|playlist add check
playlist_add_check_circle|Playlist Add Check Circle|Material|playlist add check circle
playlist_add_circle|Playlist Add Circle|Material|playlist add circle
playlist_play|Playlist Play|Material|playlist play
playlist_remove|Playlist Remove|Material|playlist remove
plumbing|Plumbing|Material|plumbing
plus_one|Plus One|Material|plus one
point_of_sale|Point Of Sale|Material|point of sale
policy|Policy|Material|policy
poll|Poll|Material|poll
polyline|Polyline|Material|polyline
polymer|Polymer|Material|polymer
portable_wifi_off|Portable Wifi Off|Material|portable wifi off
portrait|Portrait|Material|portrait
post_add|Post Add|Material|post add
power|Power|Material|power
power_input|Power Input|Material|power input
power_off|Power Off|Material|power off
power_settings_new|Power Settings New|Material|power settings new
pregnant_woman|Pregnant Woman|Material|pregnant woman
present_to_all|Present To All|Material|present to all
preview|Preview|Material|preview
price_change|Price Change|Material|price change
price_check|Price Check|Material|price check
print|Print|Material|print
print_disabled|Print Disabled|Material|print disabled
priority_high|Priority High|Material|priority high
privacy_tip|Privacy Tip|Material|privacy tip
private_connectivity|Private Connectivity|Material|private connectivity
production_quantity_limits|Production Quantity Limits|Material|production quantity limits
propane|Propane|Material|propane
propane_tank|Propane Tank|Material|propane tank
psychology_alt|Psychology Alt|Material|psychology alt
public_off|Public Off|Material|public off
publish|Publish|Material|publish
published_with_changes|Published With Changes|Material|published with changes
punch_clock|Punch Clock|Material|punch clock
push_pin|Push Pin|Material|push pin
qr_code|Qr Code|Material|qr code
qr_code_2|Qr Code 2|Material|qr code 2
qr_code_scanner|Qr Code Scanner|Material|qr code scanner
query_builder|Query Builder|Material|query builder
query_stats|Query Stats|Material|query stats
question_answer|Question Answer|Material|question answer
question_mark|Question Mark|Material|question mark
queue|Queue|Material|queue
queue_music|Queue Music|Material|queue music
queue_play_next|Queue Play Next|Material|queue play next
quickreply|Quickreply|Material|quickreply
quiz|Quiz|Material|quiz
r_mobiledata|R Mobiledata|Material|r mobiledata
radar|Radar|Material|radar
radio|Radio|Material|radio
radio_button_checked|Radio Button Checked|Material|radio button checked
radio_button_unchecked|Radio Button Unchecked|Material|radio button unchecked
railway_alert|Railway Alert|Material|railway alert
ramen_dining|Ramen Dining|Material|ramen dining
ramp_left|Ramp Left|Material|ramp left
ramp_right|Ramp Right|Material|ramp right
rate_review|Rate Review|Material|rate review
raw_off|Raw Off|Material|raw off
raw_on|Raw On|Material|raw on
read_more|Read More|Material|read more
real_estate_agent|Real Estate Agent|Material|real estate agent
receipt|Receipt|Material|receipt
receipt_long|Receipt Long|Material|receipt long
recent_actors|Recent Actors|Material|recent actors
recommend|Recommend|Material|recommend
record_voice_over|Record Voice Over|Material|record voice over
rectangle|Rectangle|Material|rectangle
recycling|Recycling|Material|recycling
redeem|Redeem|Material|redeem
redo|Redo|Material|redo
reduce_capacity|Reduce Capacity|Material|reduce capacity
refresh|Refresh|Material|refresh
remember_me|Remember Me|Material|remember me
remove|Remove|Material|remove
remove_circle|Remove Circle|Material|remove circle
remove_circle_outline|Remove Circle Outline|Material|remove circle outline
remove_done|Remove Done|Material|remove done
remove_from_queue|Remove From Queue|Material|remove from queue
remove_moderator|Remove Moderator|Material|remove moderator
remove_red_eye|Remove Red Eye|Material|remove red eye
remove_road|Remove Road|Material|remove road
remove_shopping_cart|Remove Shopping Cart|Material|remove shopping cart
reorder|Reorder|Material|reorder
repartition|Repartition|Material|repartition
repeat|Repeat|Material|repeat
repeat_on|Repeat On|Material|repeat on
repeat_one|Repeat One|Material|repeat one
repeat_one_on|Repeat One On|Material|repeat one on
replay|Replay|Material|replay
replay_10|Replay 10|Material|replay 10
replay_30|Replay 30|Material|replay 30
replay_5|Replay 5|Material|replay 5
replay_circle_filled|Replay Circle Filled|Material|replay circle filled
reply|Reply|Material|reply
reply_all|Reply All|Material|reply all
report|Report|Material|report
report_gmailerrorred|Report Gmailerrorred|Material|report gmailerrorred
report_off|Report Off|Material|report off
report_problem|Report Problem|Material|report problem
request_page|Request Page|Material|request page
request_quote|Request Quote|Material|request quote
reset_tv|Reset Tv|Material|reset tv
restart_alt|Restart Alt|Material|restart alt
restaurant_menu|Restaurant Menu|Material|restaurant menu
restore|Restore|Material|restore
restore_from_trash|Restore From Trash|Material|restore from trash
restore_page|Restore Page|Material|restore page
reviews|Reviews|Material|reviews
rice_bowl|Rice Bowl|Material|rice bowl
ring_volume|Ring Volume|Material|ring volume
rocket|Rocket|Material|rocket
roller_shades|Roller Shades|Material|roller shades
roller_shades_closed|Roller Shades Closed|Material|roller shades closed
roller_skating|Roller Skating|Material|roller skating
roofing|Roofing|Material|roofing
room|Room|Material|room
room_preferences|Room Preferences|Material|room preferences
room_service|Room Service|Material|room service
rotate_90_degrees_ccw|Rotate 90 Degrees Ccw|Material|rotate 90 degrees ccw
rotate_90_degrees_cw|Rotate 90 Degrees Cw|Material|rotate 90 degrees cw
rotate_left|Rotate Left|Material|rotate left
rotate_right|Rotate Right|Material|rotate right
roundabout_left|Roundabout Left|Material|roundabout left
roundabout_right|Roundabout Right|Material|roundabout right
rounded_corner|Rounded Corner|Material|rounded corner
route|Route|Material|route
router|Router|Material|router
rowing|Rowing|Material|rowing
rss_feed|Rss Feed|Material|rss feed
rsvp|Rsvp|Material|rsvp
rtt|Rtt|Material|rtt
rule|Rule|Material|rule
rule_folder|Rule Folder|Material|rule folder
run_circle|Run Circle|Material|run circle
running_with_errors|Running With Errors|Material|running with errors
rv_hookup|Rv Hookup|Material|rv hookup
safety_check|Safety Check|Material|safety check
safety_divider|Safety Divider|Material|safety divider
sailing|Sailing|Material|sailing
sanitizer|Sanitizer|Material|sanitizer
satellite|Satellite|Material|satellite
satellite_alt|Satellite Alt|Material|satellite alt
save|Save|Material|save
save_alt|Save Alt|Material|save alt
save_as|Save As|Material|save as
saved_search|Saved Search|Material|saved search
scale|Scale|Material|scale
scanner|Scanner|Material|scanner
scatter_plot|Scatter Plot|Material|scatter plot
schedule_send|Schedule Send|Material|schedule send
score|Score|Material|score
scoreboard|Scoreboard|Material|scoreboard
screen_lock_landscape|Screen Lock Landscape|Material|screen lock landscape
screen_lock_portrait|Screen Lock Portrait|Material|screen lock portrait
screen_lock_rotation|Screen Lock Rotation|Material|screen lock rotation
"""

private const val RAW_CHUNK_4 =
    """
screen_rotation|Screen Rotation|Material|screen rotation
screen_rotation_alt|Screen Rotation Alt|Material|screen rotation alt
screen_search_desktop|Screen Search Desktop|Material|screen search desktop
screen_share|Screen Share|Material|screen share
screenshot|Screenshot|Material|screenshot
screenshot_monitor|Screenshot Monitor|Material|screenshot monitor
scuba_diving|Scuba Diving|Material|scuba diving
sd|Sd|Material|sd
sd_card|Sd Card|Material|sd card
sd_card_alert|Sd Card Alert|Material|sd card alert
sd_storage|Sd Storage|Material|sd storage
search|Search|Material|search
search_off|Search Off|Material|search off
security|Security|Material|security
security_update|Security Update|Material|security update
security_update_good|Security Update Good|Material|security update good
security_update_warning|Security Update Warning|Material|security update warning
segment|Segment|Material|segment
select_all|Select All|Material|select all
sell|Sell|Material|sell
send|Send|Material|send
send_and_archive|Send And Archive|Material|send and archive
send_time_extension|Send Time Extension|Material|send time extension
send_to_mobile|Send To Mobile|Material|send to mobile
sensor_door|Sensor Door|Material|sensor door
sensor_occupied|Sensor Occupied|Material|sensor occupied
sensor_window|Sensor Window|Material|sensor window
sensors|Sensors|Material|sensors
sensors_off|Sensors Off|Material|sensors off
sentiment_dissatisfied|Sentiment Dissatisfied|Material|sentiment dissatisfied
sentiment_neutral|Sentiment Neutral|Material|sentiment neutral
sentiment_satisfied|Sentiment Satisfied|Material|sentiment satisfied
sentiment_satisfied_alt|Sentiment Satisfied Alt|Material|sentiment satisfied alt
sentiment_very_dissatisfied|Sentiment Very Dissatisfied|Material|sentiment very dissatisfied
sentiment_very_satisfied|Sentiment Very Satisfied|Material|sentiment very satisfied
set_meal|Set Meal|Material|set meal
settings|Settings|Material|settings
settings_accessibility|Settings Accessibility|Material|settings accessibility
settings_applications|Settings Applications|Material|settings applications
settings_backup_restore|Settings Backup Restore|Material|settings backup restore
settings_bluetooth|Settings Bluetooth|Material|settings bluetooth
settings_brightness|Settings Brightness|Material|settings brightness
settings_cell|Settings Cell|Material|settings cell
settings_ethernet|Settings Ethernet|Material|settings ethernet
settings_input_antenna|Settings Input Antenna|Material|settings input antenna
settings_input_component|Settings Input Component|Material|settings input component
settings_input_composite|Settings Input Composite|Material|settings input composite
settings_input_hdmi|Settings Input Hdmi|Material|settings input hdmi
settings_input_svideo|Settings Input Svideo|Material|settings input svideo
settings_overscan|Settings Overscan|Material|settings overscan
settings_phone|Settings Phone|Material|settings phone
settings_power|Settings Power|Material|settings power
settings_remote|Settings Remote|Material|settings remote
settings_suggest|Settings Suggest|Material|settings suggest
settings_system_daydream|Settings System Daydream|Material|settings system daydream
settings_voice|Settings Voice|Material|settings voice
severe_cold|Severe Cold|Material|severe cold
shape_line|Shape Line|Material|shape line
share|Share|Material|share
share_location|Share Location|Material|share location
shield_moon|Shield Moon|Material|shield moon
shop|Shop|Material|shop
shop_2|Shop 2|Material|shop 2
shop_two|Shop Two|Material|shop two
shopping_basket|Shopping Basket|Material|shopping basket
shopping_cart|Shopping Cart|Material|shopping cart
shopping_cart_checkout|Shopping Cart Checkout|Material|shopping cart checkout
short_text|Short Text|Material|short text
shortcut|Shortcut|Material|shortcut
shower|Shower|Material|shower
shuffle|Shuffle|Material|shuffle
shuffle_on|Shuffle On|Material|shuffle on
shutter_speed|Shutter Speed|Material|shutter speed
sick|Sick|Material|sick
sign_language|Sign Language|Material|sign language
signal_cellular_0_bar|Signal Cellular 0 Bar|Material|signal cellular 0 bar
signal_cellular_4_bar|Signal Cellular 4 Bar|Material|signal cellular 4 bar
signal_cellular_alt|Signal Cellular Alt|Material|signal cellular alt
signal_cellular_alt_1_bar|Signal Cellular Alt 1 Bar|Material|signal cellular alt 1 bar
signal_cellular_alt_2_bar|Signal Cellular Alt 2 Bar|Material|signal cellular alt 2 bar
signal_cellular_connected_no_internet_0_bar|Signal Cellular Connected No Internet 0 Bar|Material|signal cellular connected no internet 0 bar
signal_cellular_connected_no_internet_4_bar|Signal Cellular Connected No Internet 4 Bar|Material|signal cellular connected no internet 4 bar
signal_cellular_no_sim|Signal Cellular No Sim|Material|signal cellular no sim
signal_cellular_nodata|Signal Cellular Nodata|Material|signal cellular nodata
signal_cellular_null|Signal Cellular Null|Material|signal cellular null
signal_cellular_off|Signal Cellular Off|Material|signal cellular off
signal_wifi_0_bar|Signal Wifi 0 Bar|Material|signal wifi 0 bar
signal_wifi_4_bar|Signal Wifi 4 Bar|Material|signal wifi 4 bar
signal_wifi_4_bar_lock|Signal Wifi 4 Bar Lock|Material|signal wifi 4 bar lock
signal_wifi_bad|Signal Wifi Bad|Material|signal wifi bad
signal_wifi_connected_no_internet_4|Signal Wifi Connected No Internet 4|Material|signal wifi connected no internet 4
signal_wifi_off|Signal Wifi Off|Material|signal wifi off
signal_wifi_statusbar_4_bar|Signal Wifi Statusbar 4 Bar|Material|signal wifi statusbar 4 bar
signal_wifi_statusbar_connected_no_internet_4|Signal Wifi Statusbar Connected No Internet 4|Material|signal wifi statusbar connected no internet 4
signal_wifi_statusbar_null|Signal Wifi Statusbar Null|Material|signal wifi statusbar null
signpost|Signpost|Material|signpost
sim_card|Sim Card|Material|sim card
sim_card_alert|Sim Card Alert|Material|sim card alert
sim_card_download|Sim Card Download|Material|sim card download
single_bed|Single Bed|Material|single bed
sip|Sip|Material|sip
skateboarding|Skateboarding|Material|skateboarding
skip_next|Skip Next|Material|skip next
skip_previous|Skip Previous|Material|skip previous
sledding|Sledding|Material|sledding
slideshow|Slideshow|Material|slideshow
slow_motion_video|Slow Motion Video|Material|slow motion video
smart_button|Smart Button|Material|smart button
smart_display|Smart Display|Material|smart display
smart_screen|Smart Screen|Material|smart screen
smartphone|Smartphone|Material|smartphone
smoke_free|Smoke Free|Material|smoke free
smoking_rooms|Smoking Rooms|Material|smoking rooms
sms|Sms|Material|sms
sms_failed|Sms Failed|Material|sms failed
snippet_folder|Snippet Folder|Material|snippet folder
snooze|Snooze|Material|snooze
snowboarding|Snowboarding|Material|snowboarding
snowmobile|Snowmobile|Material|snowmobile
snowshoeing|Snowshoeing|Material|snowshoeing
soap|Soap|Material|soap
social_distance|Social Distance|Material|social distance
solar_power|Solar Power|Material|solar power
sort|Sort|Material|sort
sort_by_alpha|Sort By Alpha|Material|sort by alpha
sos|Sos|Material|sos
soup_kitchen|Soup Kitchen|Material|soup kitchen
source|Source|Material|source
south|South|Material|south
south_america|South America|Material|south america
south_east|South East|Material|south east
south_west|South West|Material|south west
space_bar|Space Bar|Material|space bar
space_dashboard|Space Dashboard|Material|space dashboard
spatial_audio|Spatial Audio|Material|spatial audio
spatial_audio_off|Spatial Audio Off|Material|spatial audio off
spatial_tracking|Spatial Tracking|Material|spatial tracking
speaker|Speaker|Material|speaker
speaker_group|Speaker Group|Material|speaker group
speaker_notes|Speaker Notes|Material|speaker notes
speaker_notes_off|Speaker Notes Off|Material|speaker notes off
speaker_phone|Speaker Phone|Material|speaker phone
speed|Speed|Material|speed
spellcheck|Spellcheck|Material|spellcheck
splitscreen|Splitscreen|Material|splitscreen
spoke|Spoke|Material|spoke
sports|Sports|Material|sports
sports_bar|Sports Bar|Material|sports bar
sports_baseball|Sports Baseball|Material|sports baseball
sports_cricket|Sports Cricket|Material|sports cricket
sports_football|Sports Football|Material|sports football
sports_golf|Sports Golf|Material|sports golf
sports_gymnastics|Sports Gymnastics|Material|sports gymnastics
sports_handball|Sports Handball|Material|sports handball
sports_hockey|Sports Hockey|Material|sports hockey
sports_kabaddi|Sports Kabaddi|Material|sports kabaddi
sports_martial_arts|Sports Martial Arts|Material|sports martial arts
sports_mma|Sports Mma|Material|sports mma
sports_motorsports|Sports Motorsports|Material|sports motorsports
sports_rugby|Sports Rugby|Material|sports rugby
sports_score|Sports Score|Material|sports score
sports_volleyball|Sports Volleyball|Material|sports volleyball
square|Square|Material|square
square_foot|Square Foot|Material|square foot
ssid_chart|Ssid Chart|Material|ssid chart
stacked_bar_chart|Stacked Bar Chart|Material|stacked bar chart
stacked_line_chart|Stacked Line Chart|Material|stacked line chart
stadium|Stadium|Material|stadium
stairs|Stairs|Material|stairs
star_border|Star Border|Material|star border
star_border_purple_500|Star Border Purple 500|Material|star border purple 500
star_half|Star Half|Material|star half
star_outline|Star Outline|Material|star outline
star_purple_500|Star Purple 500|Material|star purple 500
star_rate|Star Rate|Material|star rate
stars|Stars|Material|stars
start|Start|Material|start
stay_current_landscape|Stay Current Landscape|Material|stay current landscape
stay_current_portrait|Stay Current Portrait|Material|stay current portrait
stay_primary_landscape|Stay Primary Landscape|Material|stay primary landscape
stay_primary_portrait|Stay Primary Portrait|Material|stay primary portrait
sticky_note_2|Sticky Note 2|Material|sticky note 2
stop|Stop|Material|stop
stop_circle|Stop Circle|Material|stop circle
stop_screen_share|Stop Screen Share|Material|stop screen share
store|Store|Material|store
store_mall_directory|Store Mall Directory|Material|store mall directory
storm|Storm|Material|storm
straight|Straight|Material|straight
straighten|Straighten|Material|straighten
stream|Stream|Material|stream
streetview|Streetview|Material|streetview
strikethrough_s|Strikethrough S|Material|strikethrough s
stroller|Stroller|Material|stroller
style|Style|Material|style
subdirectory_arrow_left|Subdirectory Arrow Left|Material|subdirectory arrow left
subdirectory_arrow_right|Subdirectory Arrow Right|Material|subdirectory arrow right
subject|Subject|Material|subject
subscript|Subscript|Material|subscript
subscriptions|Subscriptions|Material|subscriptions
subtitles|Subtitles|Material|subtitles
subtitles_off|Subtitles Off|Material|subtitles off
subway|Subway|Material|subway
summarize|Summarize|Material|summarize
superscript|Superscript|Material|superscript
supervised_user_circle|Supervised User Circle|Material|supervised user circle
supervisor_account|Supervisor Account|Material|supervisor account
support|Support|Material|support
surfing|Surfing|Material|surfing
surround_sound|Surround Sound|Material|surround sound
swap_calls|Swap Calls|Material|swap calls
swap_horiz|Swap Horiz|Material|swap horiz
swap_horizontal_circle|Swap Horizontal Circle|Material|swap horizontal circle
swap_vert|Swap Vert|Material|swap vert
swap_vertical_circle|Swap Vertical Circle|Material|swap vertical circle
swipe|Swipe|Material|swipe
swipe_down|Swipe Down|Material|swipe down
swipe_down_alt|Swipe Down Alt|Material|swipe down alt
swipe_left|Swipe Left|Material|swipe left
swipe_left_alt|Swipe Left Alt|Material|swipe left alt
swipe_right|Swipe Right|Material|swipe right
swipe_right_alt|Swipe Right Alt|Material|swipe right alt
swipe_up|Swipe Up|Material|swipe up
swipe_up_alt|Swipe Up Alt|Material|swipe up alt
swipe_vertical|Swipe Vertical|Material|swipe vertical
switch_access_shortcut|Switch Access Shortcut|Material|switch access shortcut
switch_access_shortcut_add|Switch Access Shortcut Add|Material|switch access shortcut add
switch_account|Switch Account|Material|switch account
switch_camera|Switch Camera|Material|switch camera
switch_left|Switch Left|Material|switch left
switch_right|Switch Right|Material|switch right
switch_video|Switch Video|Material|switch video
synagogue|Synagogue|Material|synagogue
sync|Sync|Material|sync
sync_alt|Sync Alt|Material|sync alt
sync_disabled|Sync Disabled|Material|sync disabled
sync_lock|Sync Lock|Material|sync lock
sync_problem|Sync Problem|Material|sync problem
system_security_update|System Security Update|Material|system security update
system_security_update_good|System Security Update Good|Material|system security update good
system_security_update_warning|System Security Update Warning|Material|system security update warning
system_update|System Update|Material|system update
system_update_alt|System Update Alt|Material|system update alt
tab|Tab|Material|tab
tab_unselected|Tab Unselected|Material|tab unselected
table_bar|Table Bar|Material|table bar
table_chart|Table Chart|Material|table chart
table_restaurant|Table Restaurant|Material|table restaurant
table_rows|Table Rows|Material|table rows
table_view|Table View|Material|table view
tablet|Tablet|Material|tablet
tablet_android|Tablet Android|Material|tablet android
tablet_mac|Tablet Mac|Material|tablet mac
tag|Tag|Material|tag
tag_faces|Tag Faces|Material|tag faces
takeout_dining|Takeout Dining|Material|takeout dining
tap_and_play|Tap And Play|Material|tap and play
tapas|Tapas|Material|tapas
task|Task|Material|task
taxi_alert|Taxi Alert|Material|taxi alert
temple_buddhist|Temple Buddhist|Material|temple buddhist
temple_hindu|Temple Hindu|Material|temple hindu
text_decrease|Text Decrease|Material|text decrease
text_fields|Text Fields|Material|text fields
text_format|Text Format|Material|text format
text_increase|Text Increase|Material|text increase
text_rotate_up|Text Rotate Up|Material|text rotate up
text_rotate_vertical|Text Rotate Vertical|Material|text rotate vertical
text_rotation_angledown|Text Rotation Angledown|Material|text rotation angledown
text_rotation_angleup|Text Rotation Angleup|Material|text rotation angleup
text_rotation_down|Text Rotation Down|Material|text rotation down
text_rotation_none|Text Rotation None|Material|text rotation none
text_snippet|Text Snippet|Material|text snippet
textsms|Textsms|Material|textsms
texture|Texture|Material|texture
theaters|Theaters|Material|theaters
thermostat|Thermostat|Material|thermostat
thermostat_auto|Thermostat Auto|Material|thermostat auto
thumb_down|Thumb Down|Material|thumb down
thumb_down_alt|Thumb Down Alt|Material|thumb down alt
thumb_down_off_alt|Thumb Down Off Alt|Material|thumb down off alt
thumb_up|Thumb Up|Material|thumb up
thumb_up_alt|Thumb Up Alt|Material|thumb up alt
thumb_up_off_alt|Thumb Up Off Alt|Material|thumb up off alt
thumbs_up_down|Thumbs Up Down|Material|thumbs up down
thunderstorm|Thunderstorm|Material|thunderstorm
time_to_leave|Time To Leave|Material|time to leave
timelapse|Timelapse|Material|timelapse
timeline|Timeline|Material|timeline
timer_10|Timer 10|Material|timer 10
timer_10_select|Timer 10 Select|Material|timer 10 select
timer_3|Timer 3|Material|timer 3
timer_3_select|Timer 3 Select|Material|timer 3 select
timer_off|Timer Off|Material|timer off
tips_and_updates|Tips And Updates|Material|tips and updates
tire_repair|Tire Repair|Material|tire repair
title|Title|Material|title
toc|Toc|Material|toc
today|Today|Material|today
toggle_off|Toggle Off|Material|toggle off
toggle_on|Toggle On|Material|toggle on
token|Token|Material|token
toll|Toll|Material|toll
tonality|Tonality|Material|tonality
topic|Topic|Material|topic
tornado|Tornado|Material|tornado
touch_app|Touch App|Material|touch app
tour|Tour|Material|tour
track_changes|Track Changes|Material|track changes
traffic|Traffic|Material|traffic
tram|Tram|Material|tram
transcribe|Transcribe|Material|transcribe
transfer_within_a_station|Transfer Within A Station|Material|transfer within a station
transform|Transform|Material|transform
transgender|Transgender|Material|transgender
transit_enterexit|Transit Enterexit|Material|transit enterexit
travel_explore|Travel Explore|Material|travel explore
trending_down|Trending Down|Material|trending down
trending_flat|Trending Flat|Material|trending flat
trip_origin|Trip Origin|Material|trip origin
troubleshoot|Troubleshoot|Material|troubleshoot
try|Try|Material|try
tsunami|Tsunami|Material|tsunami
tty|Tty|Material|tty
tungsten|Tungsten|Material|tungsten
turn_left|Turn Left|Material|turn left
turn_right|Turn Right|Material|turn right
turn_sharp_left|Turn Sharp Left|Material|turn sharp left
turn_sharp_right|Turn Sharp Right|Material|turn sharp right
turn_slight_left|Turn Slight Left|Material|turn slight left
turn_slight_right|Turn Slight Right|Material|turn slight right
turned_in|Turned In|Material|turned in
turned_in_not|Turned In Not|Material|turned in not
tv|Tv|Material|tv
tv_off|Tv Off|Material|tv off
two_wheeler|Two Wheeler|Material|two wheeler
type_specimen|Type Specimen|Material|type specimen
u_turn_left|U Turn Left|Material|u turn left
u_turn_right|U Turn Right|Material|u turn right
umbrella|Umbrella|Material|umbrella
unarchive|Unarchive|Material|unarchive
undo|Undo|Material|undo
unfold_less|Unfold Less|Material|unfold less
unfold_less_double|Unfold Less Double|Material|unfold less double
unfold_more|Unfold More|Material|unfold more
unfold_more_double|Unfold More Double|Material|unfold more double
unpublished|Unpublished|Material|unpublished
unsubscribe|Unsubscribe|Material|unsubscribe
upcoming|Upcoming|Material|upcoming
update|Update|Material|update
update_disabled|Update Disabled|Material|update disabled
upgrade|Upgrade|Material|upgrade
upload|Upload|Material|upload
upload_file|Upload File|Material|upload file
usb|Usb|Material|usb
usb_off|Usb Off|Material|usb off
vaccines|Vaccines|Material|vaccines
vape_free|Vape Free|Material|vape free
vaping_rooms|Vaping Rooms|Material|vaping rooms
verified_user|Verified User|Material|verified user
vertical_align_bottom|Vertical Align Bottom|Material|vertical align bottom
vertical_align_center|Vertical Align Center|Material|vertical align center
vertical_align_top|Vertical Align Top|Material|vertical align top
vertical_distribute|Vertical Distribute|Material|vertical distribute
vertical_shades|Vertical Shades|Material|vertical shades
vertical_shades_closed|Vertical Shades Closed|Material|vertical shades closed
vertical_split|Vertical Split|Material|vertical split
vibration|Vibration|Material|vibration
video_call|Video Call|Material|video call
video_camera_back|Video Camera Back|Material|video camera back
video_camera_front|Video Camera Front|Material|video camera front
video_chat|Video Chat|Material|video chat
video_file|Video File|Material|video file
video_label|Video Label|Material|video label
video_library|Video Library|Material|video library
video_settings|Video Settings|Material|video settings
video_stable|Video Stable|Material|video stable
videocam_off|Videocam Off|Material|videocam off
videogame_asset|Videogame Asset|Material|videogame asset
videogame_asset_off|Videogame Asset Off|Material|videogame asset off
view_agenda|View Agenda|Material|view agenda
view_array|View Array|Material|view array
view_carousel|View Carousel|Material|view carousel
view_column|View Column|Material|view column
view_comfy|View Comfy|Material|view comfy
view_comfy_alt|View Comfy Alt|Material|view comfy alt
view_compact|View Compact|Material|view compact
view_compact_alt|View Compact Alt|Material|view compact alt
view_cozy|View Cozy|Material|view cozy
view_day|View Day|Material|view day
view_headline|View Headline|Material|view headline
view_in_ar|View In Ar|Material|view in ar
view_kanban|View Kanban|Material|view kanban
view_list|View List|Material|view list
view_module|View Module|Material|view module
view_quilt|View Quilt|Material|view quilt
view_sidebar|View Sidebar|Material|view sidebar
view_stream|View Stream|Material|view stream
view_timeline|View Timeline|Material|view timeline
view_week|View Week|Material|view week
vignette|Vignette|Material|vignette
villa|Villa|Material|villa
visibility|Visibility|Material|visibility
visibility_off|Visibility Off|Material|visibility off
voice_chat|Voice Chat|Material|voice chat
voice_over_off|Voice Over Off|Material|voice over off
voicemail|Voicemail|Material|voicemail
volcano|Volcano|Material|volcano
volume_down|Volume Down|Material|volume down
volume_mute|Volume Mute|Material|volume mute
volume_off|Volume Off|Material|volume off
volume_up|Volume Up|Material|volume up
vpn_key|Vpn Key|Material|vpn key
vpn_key_off|Vpn Key Off|Material|vpn key off
vpn_lock|Vpn Lock|Material|vpn lock
vrpano|Vrpano|Material|vrpano
wallet|Wallet|Material|wallet
wallpaper|Wallpaper|Material|wallpaper
warehouse|Warehouse|Material|warehouse
warning|Warning|Material|warning
warning_amber|Warning Amber|Material|warning amber
wash|Wash|Material|wash
watch|Watch|Material|watch
watch_later|Watch Later|Material|watch later
watch_off|Watch Off|Material|watch off
water|Water|Material|water
water_damage|Water Damage|Material|water damage
waterfall_chart|Waterfall Chart|Material|waterfall chart
waves|Waves|Material|waves
waving_hand|Waving Hand|Material|waving hand
wb_auto|Wb Auto|Material|wb auto
wb_cloudy|Wb Cloudy|Material|wb cloudy
wb_incandescent|Wb Incandescent|Material|wb incandescent
wb_iridescent|Wb Iridescent|Material|wb iridescent
wb_shade|Wb Shade|Material|wb shade
wb_twilight|Wb Twilight|Material|wb twilight
wc|Wc|Material|wc
web|Web|Material|web
web_asset|Web Asset|Material|web asset
web_asset_off|Web Asset Off|Material|web asset off
web_stories|Web Stories|Material|web stories
webhook|Webhook|Material|webhook
weekend|Weekend|Material|weekend
west|West|Material|west
whatsapp|Whatsapp|Material|whatsapp
whatshot|Whatshot|Material|whatshot
wheelchair_pickup|Wheelchair Pickup|Material|wheelchair pickup
where_to_vote|Where To Vote|Material|where to vote
width_full|Width Full|Material|width full
width_normal|Width Normal|Material|width normal
width_wide|Width Wide|Material|width wide
wifi|Wifi|Material|wifi
wifi_1_bar|Wifi 1 Bar|Material|wifi 1 bar
wifi_2_bar|Wifi 2 Bar|Material|wifi 2 bar
wifi_calling|Wifi Calling|Material|wifi calling
wifi_calling_3|Wifi Calling 3|Material|wifi calling 3
wifi_channel|Wifi Channel|Material|wifi channel
wifi_find|Wifi Find|Material|wifi find
wifi_lock|Wifi Lock|Material|wifi lock
wifi_off|Wifi Off|Material|wifi off
wifi_password|Wifi Password|Material|wifi password
wifi_protected_setup|Wifi Protected Setup|Material|wifi protected setup
wifi_tethering|Wifi Tethering|Material|wifi tethering
wifi_tethering_error|Wifi Tethering Error|Material|wifi tethering error
wifi_tethering_error_rounded|Wifi Tethering Error Rounded|Material|wifi tethering error rounded
wifi_tethering_off|Wifi Tethering Off|Material|wifi tethering off
wind_power|Wind Power|Material|wind power
window|Window|Material|window
wine_bar|Wine Bar|Material|wine bar
woman|Woman|Material|woman
woman_2|Woman 2|Material|woman 2
work|Work|Material|work
work_history|Work History|Material|work history
work_off|Work Off|Material|work off
workspaces|Workspaces|Material|workspaces
wrap_text|Wrap Text|Material|wrap text
wrong_location|Wrong Location|Material|wrong location
wysiwyg|Wysiwyg|Material|wysiwyg
yard|Yard|Material|yard
youtube_searched_for|Youtube Searched For|Material|youtube searched for
zoom_in|Zoom In|Material|zoom in
zoom_in_map|Zoom In Map|Material|zoom in map
zoom_out|Zoom Out|Material|zoom out
zoom_out_map|Zoom Out Map|Material|zoom out map
"""
