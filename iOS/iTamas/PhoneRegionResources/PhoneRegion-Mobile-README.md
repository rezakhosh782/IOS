[![Build Status](https://travis-ci.org/lovedboy/phone.svg?branch=master)](https://travis-ci.org/lovedboy/phone)

## Cell Phone Number Library

#### Installation

UsepipInstallation:

```
pip install phone

```
Or directlycloneSource code.

Use:

```
from phone import Phone
p  = Phone()
p.find(1888888)
```

### Support number segment
13\*,15\*,18\*,14[5,7],17[0,6,7,8], 19[2,3,7,9]

#### Record number of bars

499527 (updated:2023The Year12Moon)

#### Other Language Support

Download Download[phone.dat](https://github.com/lovedboy/phone/raw/master/phone/phone.dat)File can be parsed in other languages.

* [luaParsing](https://gist.github.com/lovedboy/bbff19c91e3d98388d52), If not supportedbit32, Use[This one](https://gist.github.com/lovedboy/fe7750e202572712615a)
* [goParsing](https://github.com/xluohome/phonedata)
* [NodeParsing](https://github.com/conzi/phone)
* [PHPParsing](https://github.com/shitoudev/phone-location)

#### phone.datFile format

```

        | 4 bytes |                     <- phone.dat Version number
        ------------
        | 4 bytes |                     <-  Offset of the first index
        -----------------------
        |  offset - 8            |      <-  Record District
        -----------------------
        |  index                 |      <-  Index Zone
        -----------------------

```

* `Head` The head for8byte, version number is4byte, the offset of the first index is4Byte(<4si).
* `Record District` The format of each record is"\<Provinces\>|\<City\>|\<Zip Code\>|\<Long distance area code\>\0"Each record is'\0'The end.
* `Index Zone` The format of each record is"<First seven on mobile.><Offset of Record Zone><Type of card>", The length of each index is9Byte(`<iiB`).

Parsing Steps:

 * Parse the head81 byte, get the offset of the first index in the index area.
 * In the index area, the cell phone number is recorded offset in the record area.
 * Take data at the record offset obtained from the previous step in the recording zone until encountered'\0'.

The card type I define as:

* 1 Move
* 2 Unicom
* 3 Telecommunications
* 4 Telecom Virtual Operator
* 5 Unicom Virtual Operator
* 6 Mobile Virtual Operator

## License
#### [MIT](https://opensource.org/licenses/mit-license.php)
