#!/bin/sh

rm -rf shared/src/commonMain/composeResources/values*
cp -R androidApp/src/main/res/values* shared/src/commonMain/composeResources/
